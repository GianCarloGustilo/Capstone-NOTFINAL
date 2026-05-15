package com.example.capstone.controller;

import com.example.capstone.MainApplication;
import com.example.capstone.database.UserDAO;
import com.example.capstone.model.User;
import com.example.capstone.util.SessionManager;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.stage.Stage;

public class LoginController {

    @FXML private TextField usernameField;
    @FXML private PasswordField passwordField;

    private final UserDAO userDAO = new UserDAO();

    @FXML
    public void onLogin() {
        if (usernameField.getText().trim().isEmpty() || passwordField.getText().isEmpty()) {
            showMessage("Username and password are required.");
            return;
        }

        User user = userDAO.login(usernameField.getText().trim(), passwordField.getText());

        if (user == null) {
            showMessage("Invalid username or password.");
            return;
        }

        SessionManager.getInstance().setCurrentUser(user);
        openScreen("hello-view.fxml", "CoreStock Dashboard", 1180, 720);
    }

    @FXML
    public void onCreateAccountLink() {
        openScreen("CreateAccountView.fxml", "Create CoreStock Account", 920, 640);
    }

    private void openScreen(String fxmlFile, String title, int width, int height) {
        try {
            FXMLLoader loader = new FXMLLoader(MainApplication.class.getResource(fxmlFile));
            Scene scene = new Scene(loader.load(), width, height);
            Stage stage = (Stage) usernameField.getScene().getWindow();
            stage.setTitle(title);
            stage.setScene(scene);
            stage.centerOnScreen();
        } catch (Exception e) {
            showMessage("Could not open the next screen.");
        }
    }

    private void showMessage(String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION, message, ButtonType.OK);
        alert.setHeaderText(null);
        alert.showAndWait();
    }
}
