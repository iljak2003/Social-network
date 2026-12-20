package ru.university.krasnoperov.api;

public class CreateFotoRequest {
    private String fotoName;

    public void setFotoName(String name){
        this.fotoName = name;
    }

    public String getFotoName(){
        return fotoName;
    }
}
