package ru.university.krasnoperov.api;

public class UpdateFotoRequest {

    private String fotoName;

    public void setFotoName(String name){
        this.fotoName = name;
    }

    public String getFotoName(){
        return fotoName;
    }

}
