# Dashboard routing

What happens after login: how a user reaches their dashboard, how a dashboard
holds its pages, and how logout gets back to the login window.

---

## Login → dashboard

`LoginFrame.onLogin` does this, in order:

1. `AuthenticationService.login(idOrUsername, password)` — returns the `User`,
   or `null` for a wrong ID, username or password.
2. `SessionManager.setCurrentUser(user)` — **before** any dashboard is built.
   Dashboard pages call services in their constructors, and service methods
   start with `SessionManager.requireRole(...)`, so the session must exist
   first.
3. `DashboardRouter.open(user)` — picks the frame from `user.getRole()`:

   | Role | Frame |
   | --- | --- |
   | `PATIENT` | `patient/ui/PatientDashboard` |
   | `DOCTOR` | `doctor/ui/DoctorDashboard` |
   | `ADMIN` | `admin/ui/AdminDashboard` |
   | `MANAGER` | `manager/ui/ManagerDashboard` |

   It returns `false` for an unknown role.
4. The login is logged with `AuditService` and the login window is disposed.

If building the dashboard throws (a data file can't be read, say), or the role
is unknown, `LoginFrame` shows the message, calls `SessionManager.logout()` and
stays open.

---

## BaseDashboard

`shared/ui/BaseDashboard` is the `JFrame` all four dashboards extend. It builds
the header — welcome line, role, and the **Back to Dashboard**,
**Notifications**, **Logout** and **Profile** buttons — and holds the pages in a
`CardLayout`.

A subclass only registers pages:

```java
public PatientDashboard(User user) {
    super(user);
    this.patient = (Patient) user;
    addHomePage("Home", buildHomePage());
    addPage("View Doctors", new ViewDoctorsPanel(this, patient));
    addPage("My Bills", new ViewBillsPanel(this));
    showPage("Home");
}
```

| Method | Does |
| --- | --- |
| `addHomePage(name, panel)` | Registers the page **Back to Dashboard** returns to. Call it once. |
| `addPage(name, panel)` | Registers any other page. |
| `showPage(name)` | Brings a page to the front. Hides **Back to Dashboard** on the home page. |
| `refreshHeader()` | Redraws the welcome line — called after the profile is edited. |

`showPage` throws `IllegalArgumentException` for a name that was never
registered. `CardLayout` would ignore it silently and leave the user where they
were, so a typo fails loudly instead.

The `user` field is `protected`, so a subclass reads the logged-in user from it
directly. `showPage` is `protected` too; a panel in the same package reaches home
through a package-private helper on its dashboard (`PatientDashboard.goHome()`).

### Pages that show other people's data

Pages are built once, at login. A page whose data can change while the user is
elsewhere (bookings, bills, ratings) reloads itself when shown:

```java
addComponentListener(new ComponentAdapter() {
    @Override
    public void componentShown(ComponentEvent e) {
        refreshTable();
    }
});
```

---

## Header buttons

- **Notifications** opens `NotificationFrame` for the user's inbox.
- **Profile** opens `shared/ui/ProfilePanel` — edit profile and change password,
  for every role.
- **Logout** asks to confirm, logs it with `AuditService`, calls
  `SessionManager.logout()`, disposes the dashboard and opens a new
  `LoginFrame`.

Closing a dashboard window exits the program (`EXIT_ON_CLOSE`).
