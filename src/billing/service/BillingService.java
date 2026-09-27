package billing.service;

import admin.model.ConsultationRate;
import admin.model.Insurance;
import admin.model.Medicine;
import admin.repository.ConsultationRateRepository;
import admin.repository.InsuranceRepository;
import admin.repository.MedicineRepository;
import appointment.model.Appointment;
import appointment.repository.AppointmentRepository;
import billing.model.Billing;
import billing.repository.BillingRepository;
import common.constants.FileConstants;
import common.session.SessionManager;
import medicalrecord.model.MedicalRecord;
import medicalrecord.repository.MedicalRecordRepository;
import notification.service.NotificationService;
import prescription.model.Prescription;
import prescription.repository.PrescriptionRepository;
import shared.model.User;
import shared.repository.UserRepository;
import shared.service.CreateNewID;

import java.util.ArrayList;
import java.util.List;

public class BillingService {

    private final BillingRepository repository;
    private final ConsultationRateRepository rateRepository = new ConsultationRateRepository();
    private final InsuranceRepository insuranceRepository = new InsuranceRepository();
    private final UserRepository userRepository = new UserRepository();
    private final AppointmentRepository appointmentRepository = new AppointmentRepository();
    private final MedicalRecordRepository recordRepository = new MedicalRecordRepository();
    private final PrescriptionRepository prescriptionRepository = new PrescriptionRepository();
    private final MedicineRepository medicineRepository = new MedicineRepository();

    public BillingService() {
        this(new BillingRepository());
    }

    public BillingService(BillingRepository repository) {
        if (repository == null) {
            throw new IllegalArgumentException(
                    "Billing repository cannot be null."
            );
        }

        this.repository = repository;
    }

    public Billing createBill(String appointmentId, String recordId, String insuranceId) {
        User doctor = SessionManager.requireRole("DOCTOR");
        Appointment appointment = appointmentId == null ? null : appointmentRepository.findById(appointmentId);
        if (appointment == null) {
            throw new IllegalArgumentException("Appointment " + appointmentId + " does not exist.");
        }
        if (!doctor.getUserID().equals(appointment.getDoctorId())) {
            throw new SecurityException("You can only bill for your own consultations.");
        }
        for (Billing existing : repository.getAll()) {
            if (appointmentId.equals(existing.getAppointmentId())) {
                throw new IllegalArgumentException("Appointment " + appointmentId + " has already been billed ("
                        + existing.getBillId() + ").");
            }
        }
        String patientId = appointment.getPatientId();
        User patient = userRepository.findById(patientId);
        if (patient == null || !patient.getRole().equals("PATIENT")) {
            throw new IllegalArgumentException("Patient " + patientId + " does not exist.");
        }
        MedicalRecord record = recordId == null ? null : recordRepository.findById(recordId);
        if (record == null || !record.getPatientId().equals(patientId) || !record.getDoctorId().equals(doctor.getUserID())
                || record.getVisitDate().compareTo(appointment.getDate()) < 0) {
            throw new IllegalArgumentException("Medical record " + recordId + " was not written for appointment "
                    + appointmentId + ".");
        }
        ConsultationRate rate = rateRepository.findByDoctorId(doctor.getUserID());
        if (rate == null) {
            throw new IllegalStateException(
                    "No consultation rate has been set for doctor " + doctor.getUserID() + ". Ask Admin to configure one."
            );
        }
        double fee = rate.getAmount();

        Insurance insurance = null;
        if (insuranceId != null && !insuranceId.trim().isEmpty()) {
            insurance = insuranceRepository.findById(insuranceId.trim());
            if (insurance == null) {
                throw new IllegalArgumentException("Unknown insurance plan: " + insuranceId);
            }
        }
        double deduction = insurance == null ? 0.0 : Math.min(fee, insurance.getCoverage()); // insurance never pays more than the fee
        double medicineCost = 0.0;
        for (Prescription prescription : prescriptionRepository.findByRecordId(record.getRecordId())) {
            Medicine medicine = medicineRepository.findById(prescription.getMedicineId());
            if (medicine == null) continue;
            medicineCost += medicine.getPrice();
            if (insurance != null && insurance.getMedicineIds().contains(medicine.getMedicineId())) {
                deduction += medicine.getPrice();
            }
        }
        double finalAmount = Math.max(0.0, fee + medicineCost - deduction);

        String billId = CreateNewID.newID(FileConstants.BILLING_FILE, "B");
        Billing bill = new Billing(billId, patientId, fee, deduction, finalAmount, doctor.getUserID(), medicineCost, appointmentId);
        repository.add(bill);
        new NotificationService().send(patientId, "BILLING", "New bill " + billId + " for your consultation with "
                + doctor.getFullName() + " (" + appointmentId + "): RM " + String.format("%.2f", fee + medicineCost)
                + " in total, RM " + String.format("%.2f", finalAmount) + " to pay.");
        return bill;
    }

    public void deleteBill(String billId) {
        User doctor = SessionManager.requireRole("DOCTOR");
        Billing bill = repository.findById(billId);
        if (bill == null) {
            throw new IllegalArgumentException("Bill " + billId + " was not found.");
        }
        if (!doctor.getUserID().equals(bill.getDoctorId())) {
            throw new SecurityException("You can only delete bills you created.");
        }
        repository.delete(billId);
    }

    public List<Insurance> getInsuranceOptions() {
        return insuranceRepository.findAll();
    }

    public List<Billing> getAllBillings() {
        SessionManager.requireRole("MANAGER", "ADMIN");
        return repository.getAll();
    }

    public List<Billing> getBillsForPatient(String patientId) {
        User current = SessionManager.requireRole("PATIENT", "MANAGER", "ADMIN");
        if (current.getRole().equals("PATIENT") && !current.getUserID().equals(patientId)) {
            throw new SecurityException("You can only view your own bills.");
        }
        List<Billing> bills = new ArrayList<>();
        for (Billing billing : repository.getAll()) {
            if (billing.getPatientId().equals(patientId)) {
                bills.add(billing);
            }
        }
        return bills;
    }

    public Billing getBillingById(String billId) {
        SessionManager.requireRole("MANAGER", "ADMIN");
        return repository.findById(billId);
    }

    public double getTotalConsultationFees() {
        SessionManager.requireRole("MANAGER", "ADMIN");
        double total = 0.0;

        for (Billing billing : repository.getAll()) {
            total += billing.getConsultFee();
        }

        return total;
    }

    public double getTotalInsuranceDeduction() {
        SessionManager.requireRole("MANAGER", "ADMIN");
        double total = 0.0;

        for (Billing billing : repository.getAll()) {
            total += billing.getInsuranceDeduction();
        }

        return total;
    }

    public double getTotalPatientPaid() {
        SessionManager.requireRole("MANAGER", "ADMIN");
        double total = 0.0;

        for (Billing billing : repository.getAll()) {
            total += billing.getFinalAmount();
        }

        return total;
    }

    public double getTotalMedicineCost() {
        SessionManager.requireRole("MANAGER", "ADMIN");
        double total = 0.0;

        for (Billing billing : repository.getAll()) {
            total += billing.getMedicineCost();
        }

        return total;
    }

    public double getTotalRevenue() {
        return getTotalConsultationFees() + getTotalMedicineCost();
    }

    public int getTotalBillCount() {
        SessionManager.requireRole("MANAGER", "ADMIN");
        return repository.getAll().size();
    }
}