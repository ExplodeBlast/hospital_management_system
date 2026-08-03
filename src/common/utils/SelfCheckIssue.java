package common.utils;

/**
 * One problem found in a data file: which file, which line, and what is wrong.
 */
public class SelfCheckIssue {
    private String filePath;
    private int lineNumber;
    private String message;

    /**
     * Records one problem.
     * @param filePath The file the problem is in.
     * @param lineNumber The line number, counting from 1.
     * @param message What is wrong with that line.
     */
    public SelfCheckIssue (String filePath, int lineNumber, String message){
        this.filePath = filePath;
        this.lineNumber = lineNumber;
        this.message = message;
    }

    public String getfilePath () { return filePath;}

    public int getlineNumber () { return lineNumber;}

    public String getmessage () { return message;}
}
