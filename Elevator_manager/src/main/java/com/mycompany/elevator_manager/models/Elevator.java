package com.mycompany.elevator_manager.models;

import java.util.LinkedList;
import java.util.Queue;
import java.util.logging.Logger;
import java.util.logging.FileHandler;
import java.util.logging.SimpleFormatter;

/**
 * Clase Elevator - Representa un elevador individual
 * Extiende Thread para funcionar como proceso independiente
 */
public class Elevator extends Thread {
    private int id;
    private int currentFloor;
    private Direction direction;
    private Queue<Command> commandQueue;
    private Logger logger;
    private int floorTravelTime; // milisegundos
    private int waitTime; // milisegundos
    private boolean running;
    private boolean[] internalButtons; // Botones presionados dentro del elevador
    private int totalFloors;
    
    public enum Direction {
        UP, DOWN, IDLE
    }
    
    /**
     * Constructor del Elevador
     * @param id Identificador del elevador
     * @param totalFloors Número total de pisos del edificio
     * @param floorTravelTime Tiempo en ms para viajar entre pisos
     * @param waitTime Tiempo en ms de espera en cada piso
     */
    public Elevator(int id, int totalFloors, int floorTravelTime, int waitTime) {
        this.id = id;
        this.currentFloor = 1;
        this.direction = Direction.UP;
        this.commandQueue = new LinkedList<>();
        this.floorTravelTime = floorTravelTime;
        this.waitTime = waitTime;
        this.running = false;
        this.totalFloors = totalFloors;
        this.internalButtons = new boolean[totalFloors + 1]; // +1 porque piso 0 no se usa
        
        setupLogger();
    }
    
    /**
     * Configura el sistema de logging para este elevador
     */
    private void setupLogger() {
        try {
            logger = Logger.getLogger("Elevator" + id);
            FileHandler fh = new FileHandler("elevador" + id + ".log", true);
            
            // Configurar formato simple sin caracteres especiales
            SimpleFormatter formatter = new SimpleFormatter() {
                private static final String format = "[%1$tF %1$tT] %2$s %n";
                
                @Override
                public synchronized String format(java.util.logging.LogRecord lr) {
                    return String.format(format,
                            new java.util.Date(lr.getMillis()),
                            lr.getMessage()
                    );
                }
            };
            
            fh.setFormatter(formatter);
            fh.setEncoding("UTF-8");
            logger.addHandler(fh);
            logger.setUseParentHandlers(true);
        } catch (Exception e) {
            System.err.println("Error configurando logger para elevador " + id);
            e.printStackTrace();
        }
    }
    
    /**
     * Método principal del Thread - Loop de procesamiento de comandos
     */
    @Override
    public void run() {
        running = true;
        logger.info("=== Elevador " + id + " iniciado en piso " + currentFloor + " ===");
        
        while (running) {
            try {
                processCommands();
                Thread.sleep(100); // Pequeña pausa para no consumir CPU
            } catch (InterruptedException e) {
                logger.warning("Elevador " + id + " interrumpido");
                break;
            }
        }
    }
    
    /**
     * Procesa los comandos en la cola
     */
    private void processCommands() throws InterruptedException {
        // Determinar siguiente piso
        int nextFloor = getNextFloor();
        
        if (nextFloor == -1) {
            // No hay destinos, ponerse en IDLE
            if (direction != Direction.IDLE) {
                direction = Direction.IDLE;
                logger.info("Elevador " + id + " [IDLE] En espera de comandos");
            }
            return;
        }
        
        // Moverse hacia el siguiente piso
        moveToFloor(nextFloor);
    }
    
    /**
     * Determina cuál es el siguiente piso a visitar
     * @return Número del siguiente piso, o -1 si no hay destino
     */
    private int getNextFloor() {
        // Primero verificar botones internos en la dirección actual
        if (direction == Direction.UP) {
            for (int i = currentFloor + 1; i <= totalFloors; i++) {
                if (internalButtons[i]) return i;
            }
        } else if (direction == Direction.DOWN) {
            for (int i = currentFloor - 1; i >= 1; i--) {
                if (internalButtons[i]) return i;
            }
        }
        
        // Si está IDLE, buscar el botón interno más cercano
        if (direction == Direction.IDLE) {
            // Buscar el más cercano (arriba o abajo)
            int closestFloor = -1;
            int minDistance = Integer.MAX_VALUE;
            
            for (int i = 1; i <= totalFloors; i++) {
                if (internalButtons[i]) {
                    int distance = Math.abs(i - currentFloor);
                    if (distance < minDistance) {
                        minDistance = distance;
                        closestFloor = i;
                    }
                }
            }
            
            if (closestFloor != -1) {
                return closestFloor;
            }
        }
        
        // Luego verificar comandos externos
        if (!commandQueue.isEmpty()) {
            Command cmd = commandQueue.peek();
            return cmd.getTargetFloor();
        }
        
        return -1;
    }
    
    /**
     * Mueve el elevador hacia un piso específico
     * @param targetFloor Piso destino
     */
    private void moveToFloor(int targetFloor) throws InterruptedException {
        while (currentFloor != targetFloor) {
            if (currentFloor < targetFloor) {
                currentFloor++;
                if (direction != Direction.UP) {
                    direction = Direction.UP;
                    logger.info("Elevador " + id + " >> Cambio de direccion: SUBIENDO");
                }
                logger.info("Elevador " + id + " -> Subiendo a piso " + currentFloor);
            } else {
                currentFloor--;
                if (direction != Direction.DOWN) {
                    direction = Direction.DOWN;
                    logger.info("Elevador " + id + " >> Cambio de direccion: BAJANDO");
                }
                logger.info("Elevador " + id + " -> Bajando a piso " + currentFloor);
            }
            
            Thread.sleep(floorTravelTime);
            
            if (currentFloor == targetFloor) {
                arriveAtFloor();
            }
        }
    }
    
    /**
     * Maneja la llegada a un piso
     */
    private void arriveAtFloor() throws InterruptedException {
        logger.info("Elevador " + id + " *** LLEGO A PISO " + currentFloor + " ***");
        
        // Verificar si debe parar
        if (shouldStopAtFloor()) {
            logger.info("Elevador " + id + " [PARADA] Recogiendo/dejando pasajeros en piso " + currentFloor);
            
            // Apagar botón interno si estaba presionado
            internalButtons[currentFloor] = false;
            
            // Remover comando si fue externo o reset
            if (!commandQueue.isEmpty()) {
                Command cmd = commandQueue.peek();
                if (cmd.getTargetFloor() == currentFloor) {
                    // Si era un comando de RESET y llegamos a piso 1, cambiar dirección a UP
                    if (cmd.getType() == Command.CommandType.RESET && currentFloor == 1) {
                        direction = Direction.UP;
                        logger.info("Elevador " + id + " [RESET] Posicionado en piso 1, direccion UP");
                    }
                    commandQueue.poll();
                }
            }
            
            Thread.sleep(waitTime); // Tiempo de espera en el piso
            logger.info("Elevador " + id + " [PARTIDA] Continuando desde piso " + currentFloor);
        }
    }
    
    /**
     * Determina si el elevador debe parar en el piso actual
     * @return true si debe parar, false si no
     */
    private boolean shouldStopAtFloor() {
        // Parar si hay botón interno presionado
        if (internalButtons[currentFloor]) return true;
        
        // Parar si hay comando externo para este piso
        if (!commandQueue.isEmpty()) {
            Command cmd = commandQueue.peek();
            if (cmd.getTargetFloor() == currentFloor) return true;
        }
        
        return false;
    }
    
    /**
     * Verifica si hay botones internos presionados
     * @return true si hay al menos un botón presionado
     */
    private boolean hasInternalButtonsPressed() {
        for (int i = 1; i <= totalFloors; i++) {
            if (internalButtons[i]) return true;
        }
        return false;
    }
    
    /**
     * Agrega un comando a la cola del elevador
     * @param cmd Comando a agregar
     */
    public synchronized void addCommand(Command cmd) {
        commandQueue.add(cmd);
        logger.info("Elevador " + id + " [COMANDO] Recibido: ir a piso " + cmd.getTargetFloor());
    }
    
    /**
     * Presiona un botón interno del elevador
     * @param floor Número de piso
     */
    public synchronized void pressInternalButton(int floor) {
        if (floor >= 1 && floor <= totalFloors && floor != currentFloor) {
            internalButtons[floor] = true;
            logger.info("Elevador " + id + " [BOTON] Presionado boton interno: piso " + floor);
        }
    }
    
    /**
     * Resetea el elevador a su estado inicial
     */
    public synchronized void resetElevator() {
        logger.info("Elevador " + id + " ============ RESET INICIADO ============");
        commandQueue.clear();
        for (int i = 0; i < internalButtons.length; i++) {
            internalButtons[i] = false;
        }
        direction = Direction.DOWN; // Cambiar a DOWN para que baje al piso 1
        
        // Agregar comando para volver al piso 1
        if (currentFloor != 1) {
            Command resetCommand = new Command(1, Direction.DOWN, Command.CommandType.RESET);
            commandQueue.add(resetCommand);
            logger.info("Elevador " + id + " [RESET] Regresando a piso 1 desde piso " + currentFloor);
        } else {
            logger.info("Elevador " + id + " [RESET] Ya esta en piso 1");
            direction = Direction.UP; // Si ya está en piso 1, poner dirección UP
        }
        
        logger.info("Elevador " + id + " ============ RESET COMPLETO ============");
    }
    
    /**
     * Detiene el elevador
     */
    public void stopElevator() {
        running = false;
        logger.info("Elevador " + id + " === DETENIDO ===");
    }
    
    // Getters
    public int getElevatorId() { 
        return id; 
    }
    
    public int getCurrentFloor() { 
        return currentFloor; 
    }
    
    public Direction getDirection() { 
        return direction; 
    }
    
    public boolean[] getInternalButtons() { 
        return internalButtons; 
    }
    
    public int getCommandQueueSize() { 
        return commandQueue.size(); 
    }
    
    public boolean isRunning() { 
        return running; 
    }
}