package com.mycompany.elevator_manager.controllers;

import com.mycompany.elevator_manager.models.Elevator;
import com.mycompany.elevator_manager.models.Command;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Logger;

/**
 * Controlador principal del sistema de elevadores
 * Maneja la lógica de decisión para asignar elevadores a peticiones
 */
public class ElevatorController extends Thread {
    private List<Elevator> elevators;
    private int totalFloors;
    private Logger logger;
    private boolean running;
    
    /**
     * Constructor del controlador
     * @param numElevators Número de elevadores en el sistema
     * @param totalFloors Número total de pisos
     * @param floorTravelTime Tiempo de viaje entre pisos (ms)
     * @param waitTime Tiempo de espera en cada piso (ms)
     */
    public ElevatorController(int numElevators, int totalFloors, int floorTravelTime, int waitTime) {
        this.totalFloors = totalFloors;
        this.elevators = new ArrayList<>();
        this.running = false;
        this.logger = Logger.getLogger("ElevatorController");
        
        // Crear elevadores
        for (int i = 1; i <= numElevators; i++) {
            Elevator elevator = new Elevator(i, totalFloors, floorTravelTime, waitTime);
            elevators.add(elevator);
        }
        
        logger.info("========================================");
        logger.info("Sistema inicializado: " + numElevators + " elevadores, " + totalFloors + " pisos");
        logger.info("Tiempo de viaje: " + floorTravelTime + "ms, Tiempo de espera: " + waitTime + "ms");
        logger.info("========================================");
    }
    
    /**
     * Inicia la simulación - arranca todos los elevadores
     */
    public void startSimulation() {
        running = true;
        // Iniciar todos los elevadores
        for (Elevator elevator : elevators) {
            elevator.start();
        }
        logger.info(">>> SIMULACION INICIADA <<<");
    }
    
    /**
     * Detiene la simulación - para todos los elevadores
     */
    public void stopSimulation() {
        running = false;
        // Detener todos los elevadores
        for (Elevator elevator : elevators) {
            elevator.stopElevator();
        }
        logger.info(">>> SIMULACION DETENIDA <<<");
    }
    
    /**
     * Resetea todos los elevadores del sistema
     */
    public void resetAllElevators() {
        logger.info("======== RESET DEL SISTEMA COMPLETO ========");
        for (Elevator elevator : elevators) {
            elevator.resetElevator();
        }
        logger.info("======== RESET FINALIZADO ========");
    }
    
    /**
     * Procesa una petición de elevador desde un piso
     * Utiliza algoritmo inteligente para seleccionar el mejor elevador
     * @param floor Piso donde se solicita el elevador
     * @param direction Dirección deseada (UP/DOWN)
     */
    public void requestElevator(int floor, Elevator.Direction direction) {
        logger.info("--------------------------------------------------");
        logger.info("[PETICION] Piso " + floor + " solicita elevador direccion " + direction);
        
        Elevator bestElevator = selectBestElevator(floor, direction);
        
        if (bestElevator != null) {
            Command cmd = new Command(floor, direction, Command.CommandType.EXTERNAL_CALL);
            bestElevator.addCommand(cmd);
            logger.info("[ASIGNACION] Elevador " + bestElevator.getElevatorId() + " asignado para piso " + floor);
        } else {
            logger.warning("[ERROR] No se encontro elevador disponible para piso " + floor);
        }
        logger.info("--------------------------------------------------");
    }
    
    /**
     * Algoritmo de selección del mejor elevador
     * 
     * Criterios de selección (en orden de prioridad):
     * 1. Elevador en el mismo piso y misma dirección o IDLE
     * 2. Elevador moviéndose hacia el piso en la misma dirección (puede recoger en el camino)
     * 3. Elevador más cercano en IDLE
     * 4. Elevador con menos comandos pendientes que esté en dirección opuesta
     * 
     * @param targetFloor Piso solicitado
     * @param requestedDirection Dirección solicitada
     * @return El mejor elevador para atender la petición
     */
    private Elevator selectBestElevator(int targetFloor, Elevator.Direction requestedDirection) {
        Elevator bestElevator = null;
        int bestScore = Integer.MAX_VALUE;
        
        for (Elevator elevator : elevators) {
            int score = calculateScore(elevator, targetFloor, requestedDirection);
            
            if (score < bestScore) {
                bestScore = score;
                bestElevator = elevator;
            }
        }
        
        return bestElevator;
    }
    
    /**
     * Calcula el score (puntuación) de un elevador para una petición
     * Menor score = mejor candidato
     * 
     * @param elevator Elevador a evaluar
     * @param targetFloor Piso objetivo
     * @param requestedDirection Dirección solicitada
     * @return Score del elevador (menor es mejor)
     */
    private int calculateScore(Elevator elevator, int targetFloor, Elevator.Direction requestedDirection) {
        int currentFloor = elevator.getCurrentFloor();
        Elevator.Direction currentDirection = elevator.getDirection();
        int distance = Math.abs(targetFloor - currentFloor);
        
        // Caso 1: Elevador en el mismo piso y IDLE (ÓPTIMO)
        if (currentFloor == targetFloor && currentDirection == Elevator.Direction.IDLE) {
            return 0;
        }
        
        // Caso 2: Elevador moviéndose en la misma dirección y puede recoger en el camino
        if (currentDirection == requestedDirection) {
            if (requestedDirection == Elevator.Direction.UP && currentFloor < targetFloor) {
                return distance; // Puede recoger en el camino subiendo
            } else if (requestedDirection == Elevator.Direction.DOWN && currentFloor > targetFloor) {
                return distance; // Puede recoger en el camino bajando
            }
        }
        
        // Caso 3: Elevador IDLE (no está en movimiento)
        if (currentDirection == Elevator.Direction.IDLE) {
            return distance + 10; // Penalización menor por tener que iniciar movimiento
        }
        
        // Caso 4: Elevador en dirección opuesta (debe completar su recorrido primero)
        // Estimación: distancia hasta el extremo + distancia del extremo al objetivo
        int penalty = 1000;
        if (currentDirection == Elevator.Direction.UP) {
            // Debe subir hasta el tope, luego bajar al objetivo
            int distanceToTop = totalFloors - currentFloor;
            penalty = distanceToTop + (totalFloors - targetFloor);
        } else if (currentDirection == Elevator.Direction.DOWN) {
            // Debe bajar hasta el piso 1, luego subir al objetivo
            int distanceToBottom = currentFloor - 1;
            penalty = distanceToBottom + (targetFloor - 1);
        }
        
        // Añadir cantidad de comandos pendientes como factor adicional
        // Más comandos = más ocupado = más tiempo de espera
        penalty += elevator.getCommandQueueSize() * 5;
        
        return penalty;
    }
    
    /**
     * Obtiene la lista de todos los elevadores
     * @return Lista de elevadores
     */
    public List<Elevator> getElevators() {
        return elevators;
    }
    
    /**
     * Verifica si la simulación está corriendo
     * @return true si está corriendo, false si no
     */
    public boolean isRunning() {
        return running;
    }
}