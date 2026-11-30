package com.faceattend;

import com.faceattend.api.ApiServer;
import com.faceattend.ui.LoginFrame;

import javax.swing.SwingUtilities;

public class Main {

    public static void main(String[] args) throws Exception {
        ApiServer.start();
        SwingUtilities.invokeLater(() -> new LoginFrame().setVisible(true));
    }
}