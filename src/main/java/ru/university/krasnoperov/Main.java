package ru.university.krasnoperov;

import ru.university.krasnoperov.exception.DatabaseException;


import org.h2.jdbcx.JdbcDataSource;
import ru.university.krasnoperov.controller.CmdController;
import ru.university.krasnoperov.repository.Relations;
import ru.university.krasnoperov.repository.RelationsInDB;
import ru.university.krasnoperov.repository.UserFoto;
import ru.university.krasnoperov.repository.UserFotoInDB;
import ru.university.krasnoperov.repository.UserRepo;
import ru.university.krasnoperov.repository.UserRepoInDB;
import ru.university.krasnoperov.service.FotoService;
import ru.university.krasnoperov.service.ProfileSevice;
import ru.university.krasnoperov.service.RelationService;

import java.util.Scanner;

public class Main {
    public static void main(String[] args) {

        try {
            run();
        } catch (DatabaseException e) {
            System.out.println("Не удалось запустить приложение. " + e.getMessage());
        }
    }

    private static void run() {
        JdbcDataSource dataSource = new JdbcDataSource();
        dataSource.setURL("jdbc:h2:./data/appdb;AUTO_SERVER=TRUE");
        dataSource.setUser("sa");
        dataSource.setPassword("");

        UserRepo userRepo = new UserRepoInDB(dataSource);
        UserFoto userFoto = new UserFotoInDB(dataSource);
        Relations relations = new RelationsInDB(dataSource);

        ProfileSevice profileService = new ProfileSevice(userRepo, relations);
        RelationService relationService = new RelationService(relations, userRepo);
        FotoService fotoService = new FotoService(userRepo, relations, userFoto);

        Scanner scanner = new Scanner(System.in);
        CmdController cmdController = new CmdController(profileService, relationService, fotoService, scanner);
        cmdController.run();
    }
}
