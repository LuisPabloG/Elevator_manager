package com.mycompany.elevator_manager.views;

import com.mycompany.elevator_manager.controllers.ElevatorController;
import com.mycompany.elevator_manager.models.Elevator;
import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import javax.swing.JScrollBar;
// ... tus otras importaciones

/**
 * Interfaz Gráfica Principal del Sistema Elevator Manager
 * Maneja toda la visualización y controles del sistema
 */
public class MainGUI extends JFrame {
    private ElevatorController controller;
    private JPanel elevatorPanel;
    private JPanel controlPanel;
    private JTextArea logArea;
    private JButton startButton;
    private JButton stopButton;
    private JButton resetButton;
    private boolean isRunning = false;
    
    // Configuración del sistema
    private int numElevators;
    private int totalFloors;
    private int floorTravelTime;
    private int waitTime;
    
    /**
     * Constructor de la GUI principal
     * Inicializa la ventana y solicita configuración al usuario
     */
    public MainGUI() {
        setTitle("Elevator Manager System");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1200, 800);
        setLocationRelativeTo(null);
        
        // Primero pedir configuración
        showConfigurationDialog();
        
        // Inicializar componentes
        initComponents();
        
        setVisible(true);
    }
    
    /**
     * Muestra el diálogo de configuración inicial del sistema
     */
    private void showConfigurationDialog() {
        JPanel configPanel = new JPanel(new GridLayout(4, 2, 10, 10));
        configPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        
        JTextField elevatorsField = new JTextField("3");
        JTextField floorsField = new JTextField("10");
        JTextField travelTimeField = new JTextField("1000");
        JTextField waitTimeField = new JTextField("2000");
        
        configPanel.add(new JLabel("Número de Elevadores:"));
        configPanel.add(elevatorsField);
        configPanel.add(new JLabel("Número de Pisos:"));
        configPanel.add(floorsField);
        configPanel.add(new JLabel("Tiempo de viaje entre pisos (ms):"));
        configPanel.add(travelTimeField);
        configPanel.add(new JLabel("Tiempo de espera en piso (ms):"));
        configPanel.add(waitTimeField);
        
        int result = JOptionPane.showConfirmDialog(null, configPanel, 
                "Configuración del Sistema de Elevadores", JOptionPane.OK_CANCEL_OPTION, 
                JOptionPane.PLAIN_MESSAGE);
        
        if (result == JOptionPane.OK_OPTION) {
            try {
                numElevators = Integer.parseInt(elevatorsField.getText());
                totalFloors = Integer.parseInt(floorsField.getText());
                floorTravelTime = Integer.parseInt(travelTimeField.getText());
                waitTime = Integer.parseInt(waitTimeField.getText());
                
                // Validaciones básicas
                if (numElevators < 1 || totalFloors < 2 || floorTravelTime < 100 || waitTime < 100) {
                    throw new IllegalArgumentException("Valores fuera de rango válido");
                }
                
                // Crear el controlador con la configuración
                controller = new ElevatorController(numElevators, totalFloors, floorTravelTime, waitTime);
            } catch (Exception e) {
                JOptionPane.showMessageDialog(null, 
                    "Error: Valores inválidos. Usando configuración por defecto.\n" +
                    "Elevadores: 3, Pisos: 10, Viaje: 1000ms, Espera: 2000ms", 
                    "Configuración", JOptionPane.WARNING_MESSAGE);
                numElevators = 3;
                totalFloors = 10;
                floorTravelTime = 1000;
                waitTime = 2000;
                controller = new ElevatorController(numElevators, totalFloors, floorTravelTime, waitTime);
            }
        } else {
            System.exit(0);
        }
    }
    
    /**
     * Inicializa todos los componentes de la interfaz
     */
    private void initComponents() {
        setLayout(new BorderLayout(10, 10));
        
        // Panel superior - Control
        createControlPanel();
        add(controlPanel, BorderLayout.NORTH);
        
        // Panel central - Elevadores
        createElevatorPanel();
        add(new JScrollPane(elevatorPanel), BorderLayout.CENTER);
        
        // Panel derecho - Logs y controles de petición
        createRightPanel();
        
        // Timer para actualizar la interfaz cada 500ms
        Timer updateTimer = new Timer(500, e -> updateElevatorDisplay());
        updateTimer.start();
    }
    
    /**
     * Crea el panel de control superior (Start, Stop, Reset)
     */
    private void createControlPanel() {
        controlPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 15, 10));
        controlPanel.setBorder(BorderFactory.createTitledBorder("Control del Sistema"));
        controlPanel.setBackground(new Color(240, 240, 240));
        
        startButton = new JButton("Iniciar Simulación");
        stopButton = new JButton("Detener Simulación");
        resetButton = new JButton("Reset Sistema");
        
        // Estilo de botones
        startButton.setBackground(new Color(76, 175, 80));
        startButton.setForeground(Color.WHITE);
        startButton.setFont(new Font("Arial", Font.BOLD, 14));
        
        stopButton.setBackground(new Color(244, 67, 54));
        stopButton.setForeground(Color.WHITE);
        stopButton.setFont(new Font("Arial", Font.BOLD, 14));
        stopButton.setEnabled(false);
        
        resetButton.setBackground(new Color(33, 150, 243));
        resetButton.setForeground(Color.WHITE);
        resetButton.setFont(new Font("Arial", Font.BOLD, 14));
        
        startButton.addActionListener(e -> startSimulation());
        stopButton.addActionListener(e -> stopSimulation());
        resetButton.addActionListener(e -> resetSystem());
        
        controlPanel.add(startButton);
        controlPanel.add(stopButton);
        controlPanel.add(resetButton);
        
        // Label de información
        JLabel infoLabel = new JLabel("  |  Elevadores: " + numElevators + 
                                       " | Pisos: " + totalFloors);
        infoLabel.setFont(new Font("Arial", Font.PLAIN, 12));
        controlPanel.add(infoLabel);
    }
    
    /**
     * Crea el panel central que muestra todos los elevadores
     */
    private void createElevatorPanel() {
        elevatorPanel = new JPanel(new GridLayout(1, numElevators, 10, 10));
        elevatorPanel.setBorder(BorderFactory.createTitledBorder("Estado de Elevadores"));
        elevatorPanel.setBackground(Color.WHITE);
        
        for (Elevator elevator : controller.getElevators()) {
            JPanel singleElevatorPanel = createSingleElevatorPanel(elevator);
            elevatorPanel.add(singleElevatorPanel);
        }
    }
    
    /**
     * Crea el panel de visualización de un elevador individual
     * @param elevator El elevador a visualizar
     * @return Panel con la información del elevador
     */
    private JPanel createSingleElevatorPanel(Elevator elevator) {
        JPanel panel = new JPanel(new BorderLayout(5, 5));
        panel.setBorder(BorderFactory.createLineBorder(new Color(100, 100, 100), 2));
        panel.setBackground(Color.WHITE);
        
        // Título con ID del elevador
        JLabel titleLabel = new JLabel("Elevador " + elevator.getElevatorId(), SwingConstants.CENTER);
        titleLabel.setFont(new Font("Arial", Font.BOLD, 16));
        titleLabel.setOpaque(true);
        titleLabel.setBackground(new Color(63, 81, 181));
        titleLabel.setForeground(Color.WHITE);
        titleLabel.setBorder(BorderFactory.createEmptyBorder(10, 5, 10, 5));
        panel.add(titleLabel, BorderLayout.NORTH);
        
        // Área de información del elevador
        JTextArea infoArea = new JTextArea(15, 15);
        infoArea.setEditable(false);
        infoArea.setFont(new Font("Monospaced", Font.PLAIN, 12));
        infoArea.setBackground(new Color(250, 250, 250));
        JScrollPane infoScroll = new JScrollPane(infoArea);
        panel.add(infoScroll, BorderLayout.CENTER);
        
        // Panel de botones internos del elevador
        JPanel buttonPanel = new JPanel(new GridLayout(0, 3, 2, 2));
        buttonPanel.setBorder(BorderFactory.createTitledBorder("Botones Internos"));
        buttonPanel.setBackground(Color.WHITE);
        
        // Crear botones de pisos (de mayor a menor)
        for (int floor = totalFloors; floor >= 1; floor--) {
            final int f = floor;
            JButton floorButton = new JButton(String.valueOf(floor));
            floorButton.setFont(new Font("Arial", Font.BOLD, 11));
            floorButton.setBackground(new Color(224, 224, 224));
            floorButton.setFocusPainted(false);
            
            floorButton.addActionListener(e -> {
                elevator.pressInternalButton(f);
                logArea.append("Botón " + f + " presionado en Elevador " + elevator.getElevatorId() + "\n");
                floorButton.setBackground(new Color(255, 235, 59)); // Amarillo cuando presionado
            });
            buttonPanel.add(floorButton);
        }
        
        panel.add(buttonPanel, BorderLayout.SOUTH);
        
        return panel;
    }
    
    /**
     * Crea el panel derecho con controles de peticiones y logs
     */
    private void createRightPanel() {
        JPanel rightPanel = new JPanel(new BorderLayout(5, 5));
        rightPanel.setPreferredSize(new Dimension(350, 0));
        rightPanel.setBackground(Color.WHITE);
        
        // Panel de peticiones de elevador
        JPanel requestPanel = new JPanel(new GridBagLayout());
        requestPanel.setBorder(BorderFactory.createTitledBorder("Solicitar Elevador"));
        requestPanel.setBackground(new Color(240, 248, 255));
        
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.insets = new Insets(5, 5, 5, 5);
        
        gbc.gridx = 0; gbc.gridy = 0;
        requestPanel.add(new JLabel("Piso:"), gbc);
        
        JSpinner floorSpinner = new JSpinner(new SpinnerNumberModel(1, 1, totalFloors, 1));
        ((JSpinner.DefaultEditor) floorSpinner.getEditor()).getTextField().setFont(new Font("Arial", Font.BOLD, 14));
        gbc.gridx = 1;
        requestPanel.add(floorSpinner, gbc);
        
        gbc.gridx = 0; gbc.gridy = 1;
        requestPanel.add(new JLabel("Dirección:"), gbc);
        
        JComboBox<String> directionCombo = new JComboBox<>(new String[]{"ARRIBA", "ABAJO"});
        directionCombo.setFont(new Font("Arial", Font.BOLD, 12));
        gbc.gridx = 1;
        requestPanel.add(directionCombo, gbc);
        
        JButton requestButton = new JButton("Llamar Elevador");
        requestButton.setFont(new Font("Arial", Font.BOLD, 14));
        requestButton.setBackground(new Color(255, 152, 0));
        requestButton.setForeground(Color.WHITE);
        requestButton.setFocusPainted(false);
        gbc.gridx = 0; gbc.gridy = 2; gbc.gridwidth = 2;
        requestPanel.add(requestButton, gbc);
        
        requestButton.addActionListener(e -> {
            int floor = (int) floorSpinner.getValue();
            String dirStr = (String) directionCombo.getSelectedItem();
            Elevator.Direction dir = dirStr.startsWith("ARRIBA") ? Elevator.Direction.UP : Elevator.Direction.DOWN;
            
            controller.requestElevator(floor, dir);
            logArea.append("Petición enviada: Piso " + floor + " - " + dirStr + "\n");
            logArea.setCaretPosition(logArea.getDocument().getLength());
        });
        
        rightPanel.add(requestPanel, BorderLayout.NORTH);
        
        // Área de logs
        logArea = new JTextArea();
        logArea.setEditable(false);
        logArea.setFont(new Font("Monospaced", Font.PLAIN, 11));
        logArea.setLineWrap(true);
        logArea.setWrapStyleWord(true);
        logArea.setBackground(new Color(250, 250, 250));
        
        JScrollPane logScroll = new JScrollPane(logArea);
        logScroll.setBorder(BorderFactory.createTitledBorder("Log de Eventos"));
        
        rightPanel.add(logScroll, BorderLayout.CENTER);
        
        add(rightPanel, BorderLayout.EAST);
    }
    
    /**
     * Actualiza la visualización de todos los elevadores
     * Se ejecuta periódicamente mediante un Timer
     */
    private void updateElevatorDisplay() {
        if (elevatorPanel != null && controller != null) {
            Component[] components = elevatorPanel.getComponents();
            int i = 0;
            
            for (Elevator elevator : controller.getElevators()) {
                if (i < components.length) {
                    JPanel panel = (JPanel) components[i];
                    
                    // Obtener el área de información y el scroll
                    JScrollPane scroll = (JScrollPane) panel.getComponent(1);
                    JTextArea area = (JTextArea) scroll.getViewport().getView();
                    
                    // --- INICIO DE LA MODIFICACIÓN 1 ---
                    // 1. Guardar la posición actual del scroll
                    int scrollValue = scroll.getVerticalScrollBar().getValue();
                    // --- FIN DE LA MODIFICACIÓN 1 ---

                    // Actualizar información del elevador
                    StringBuilder info = new StringBuilder();
                    info.append("=======================\n");
                    info.append("Piso Actual: ").append(elevator.getCurrentFloor()).append("\n");
                    info.append("Dirección: ").append(getDirectionSymbol(elevator.getDirection())).append("\n");
                    info.append("Comandos Pendientes: ").append(elevator.getCommandQueueSize()).append("\n\n");
                    
                    // Generar y añadir el arte ASCII del edificio
                    info.append(createElevatorShaftArt(elevator.getCurrentFloor(), totalFloors));
                    info.append("\n=======================\n");
                    
                    info.append("Botones Encendidos:\n");
                    boolean[] buttons = elevator.getInternalButtons();
                    boolean hasButtons = false;
                    for (int f = totalFloors; f >= 1; f--) {
                        if (buttons[f]) {
                            info.append("  > Piso ").append(f).append("\n");
                            hasButtons = true;
                        }
                    }
                    if (!hasButtons) {
                        info.append("  (ninguno)\n");
                    }
                    
                    area.setText(info.toString());
                    
                    // --- INICIO DE LA MODIFICACIÓN 2 ---
                    // 2. Restaurar la posición del scroll
                    // Se usa invokeLater para asegurar que se ejecute después de que Swing procese el setText()
                    SwingUtilities.invokeLater(() -> {
                        scroll.getVerticalScrollBar().setValue(scrollValue);
                    });
                    // --- FIN DE LA MODIFICACIÓN 2 ---
                }
                i++;
            }
        }
    }
    
    /**
     * Genera una representación ASCII del elevador en el edificio.
     * @param currentFloor El piso actual del elevador
     * @param totalFloors El total de pisos del edificio
     * @return String con el dibujo ASCII
     */
    private String createElevatorShaftArt(int currentFloor, int totalFloors) {
        StringBuilder art = new StringBuilder();
        art.append("   ||||||||||\n"); // Techo
        
        for (int i = totalFloors; i >= 1; i--) {
            art.append("   || ");
            if (i == currentFloor) {
                art.append(" [] "); // Representación del elevador
            } else {
                // Formato para alinear números de 1 y 2 dígitos (ej. " 9  " o " 10 ")
                art.append(String.format(" %-2d ", i)); 
            }
            art.append(" ||\n");
            art.append("   ||______|| \n"); // Piso
        }
        
        art.append("  /__________\\ \n"); // Base
        return art.toString();
    }
    
    /**
     * Obtiene el símbolo visual de la dirección
     * @param direction Dirección del elevador
     * @return Símbolo y texto descriptivo
     */
    private String getDirectionSymbol(Elevator.Direction direction) {
        switch (direction) {
            case UP: return "ARRIBA";
            case DOWN: return "ABAJO";
            case IDLE: return "DETENIDO";
            default: return "?";
        }
    }
    
    /**
     * Inicia la simulación
     */
    private void startSimulation() {
        controller.startSimulation();
        isRunning = true;
        startButton.setEnabled(false);
        stopButton.setEnabled(true);
        logArea.append("\n=== SIMULACIÓN INICIADA ===\n\n");
        logArea.setCaretPosition(logArea.getDocument().getLength());
    }
    
    /**
     * Detiene la simulación
     */
    private void stopSimulation() {
        controller.stopSimulation();
        isRunning = false;
        startButton.setEnabled(true);
        stopButton.setEnabled(false);
        logArea.append("\n=== SIMULACIÓN DETENIDA ===\n\n");
        logArea.setCaretPosition(logArea.getDocument().getLength());
    }
    
    /**
     * Resetea el sistema completo
     */
    private void resetSystem() {
        int confirm = JOptionPane.showConfirmDialog(this, 
            "¿Está seguro de resetear el sistema?\nTodos los elevadores volverán al piso 1.", 
            "Confirmar Reset", 
            JOptionPane.YES_NO_OPTION);
        
        if (confirm == JOptionPane.YES_OPTION) {
            controller.resetAllElevators();
            logArea.append("\n=== SISTEMA RESETEADO ===\n\n");
            logArea.setCaretPosition(logArea.getDocument().getLength());
        }
    }
    
    /**
     * Método main para ejecutar la interfaz
     * @param args Argumentos de línea de comandos (no utilizados)
     */
    public static void main(String[] args) {
        // Configurar Look and Feel del sistema
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception e) {
            e.printStackTrace();
        }
        
        SwingUtilities.invokeLater(() -> new MainGUI());
    }
}

