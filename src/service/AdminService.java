package service;

import java.util.Scanner;
import java.util.ArrayList;

import filehandling.FileManager;
import model.User;

public class AdminService {

    @Deprecated
    public void manageStudents() {
        throw legacyConsoleDisabled();
    }

    @Deprecated
    public void manageStaff() {
        throw legacyConsoleDisabled();
    }

    @Deprecated
    public void viewStaff() {
        throw legacyConsoleDisabled();
    }

    @Deprecated
    public void searchStaff() {
        throw legacyConsoleDisabled();
    }

    @Deprecated
    public void managePayments() {
        throw legacyConsoleDisabled();
    }

    private UnsupportedOperationException legacyConsoleDisabled() {
        return new UnsupportedOperationException(
                "The legacy console workflow is disabled. "
                + "Start SDAMS with gui.LoginForm.");
    }
}