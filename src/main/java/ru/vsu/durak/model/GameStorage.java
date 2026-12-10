
package ru.vsu.durak.model;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.nio.file.Files;
import java.nio.file.Path;
import java.io.IOException;

/** Сохранение и загрузка партии. */
public class GameStorage {

    private final Gson gson = new GsonBuilder()
            .setPrettyPrinting()
            .create();

    /** Сохраняет партию в файл. */
    public void save(GameEngine engine, String fileName) //сериализация
            throws IOException {

        String json = gson.toJson(engine);//преобразование событий в форм JSON

        Path path = Path.of(fileName);// создание пути к файлу

        Files.writeString(path, json);// запись в файл
    }

    /** Загружает партию из файла. */
    public GameEngine load(String fileName)//десиариализация
            throws IOException {

        Path path = Path.of(fileName);

        String json = Files.readString(path);//загрузка в файл

        GameEngine engine = gson.fromJson( //чтение содержимого файла
                json, GameEngine.class);

        if (engine == null || engine.getState() == null) {
            throw new IllegalArgumentException(
                    "Некорректное сохранение");
        }

        return engine;
    }
}
