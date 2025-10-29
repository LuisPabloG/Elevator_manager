package com.mycompany.elevator_manager.models;

/**
 * Clase que representa un comando para el elevador
 * Puede ser una llamada externa, interna o un reset
 */
public class Command {
    private int targetFloor;
    private Elevator.Direction requestedDirection;
    private CommandType type;
    
    public enum CommandType {
        EXTERNAL_CALL,  // Llamada desde un piso (botón fuera del elevador)
        INTERNAL_CALL,  // Botón presionado dentro del elevador
        RESET           // Comando de reset para volver a piso 1
    }
    
    /**
     * Constructor del comando
     * @param targetFloor Piso destino
     * @param requestedDirection Dirección solicitada
     * @param type Tipo de comando
     */
    public Command(int targetFloor, Elevator.Direction requestedDirection, CommandType type) {
        this.targetFloor = targetFloor;
        this.requestedDirection = requestedDirection;
        this.type = type;
    }
    
    public int getTargetFloor() {
        return targetFloor;
    }
    
    public Elevator.Direction getRequestedDirection() {
        return requestedDirection;
    }
    
    public CommandType getType() {
        return type;
    }
    
    @Override
    public String toString() {
        return "Command{floor=" + targetFloor + ", direction=" + requestedDirection + ", type=" + type + "}";
    }
}