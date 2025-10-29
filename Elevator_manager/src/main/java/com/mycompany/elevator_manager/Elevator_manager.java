package com.mycompany.elevator_manager;

import com.mycompany.elevator_manager.views.MainGUI;
import javax.swing.SwingUtilities;

/**
 * Clase principal del sistema Elevator Manager
 * Inicia la aplicación y carga la interfaz gráfica
 */
public class Elevator_manager {
    public static void main(String[] args) {
        // Iniciar la interfaz gráfica en el Event Dispatch Thread
        SwingUtilities.invokeLater(() -> {
            new MainGUI();
        });
    }
}