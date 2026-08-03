package common.utils;

import java.io.PrintStream;
import java.util.ArrayList;
import java.util.List;

/**
 * Collects every problem found by a self-check run.
 */
public class SelfCheckReport {
    List<SelfCheckIssue> issues = new ArrayList<>();

    /**
     * Adds a problem to the report.
     * @param issue The problem to record.
     */
    public void add (SelfCheckIssue issue) {
        issues.add(issue);
    }

    /**
     * Checks whether anything was wrong.
     * @return true if at least one problem was recorded.
     */
    public boolean hasIssues () {
        if (issues.isEmpty()){
            return false;
        }
        return true;
    }

    public List<SelfCheckIssue> getIssues () {
        return issues;
    }

    /**
     * Prints every problem, one per line.
     * @param out Where to print, usually System.out.
     */
    public void printTo (PrintStream out) {

        for (SelfCheckIssue issue: issues){
            out.println(issue.getfilePath() + " line " + issue.getlineNumber() + ": " + issue.getmessage());
        }
    }
}
