package ru.university.krasnoperov.api;

import java.util.UUID;

public class UpdateRelationsRequest {

    private UUID idToSub;

    public void setIdToSub(UUID idToSub){
        this.idToSub = idToSub;
    }

    public UUID getIdToSub(){
        return idToSub;
    }

}
