package com.booking.ticket.services;

import com.booking.ticket.entities.Train;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;
import java.util.OptionalInt;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

public class TrainService {

    private static final Logger LOGGER = Logger.getLogger(TrainService.class.getName());

    private List<Train> trainList;
    private static final Path TRAIN_DB_PATH = Paths.get(System.getProperty("user.dir"), "app", "src", "main", "java", "com", "booking", "ticket", "localDb", "trains.json");

    public TrainService() throws IOException {
        File trains = TRAIN_DB_PATH.toFile();
        if (!trains.exists()) {
            trainList = new ArrayList<>();
            saveTrainListToFile();
            return;
        }

        try {
            String json = new String(Files.readAllBytes(TRAIN_DB_PATH), StandardCharsets.UTF_8).trim();
            if (json.isEmpty() || json.equals("[]")) {
                trainList = new ArrayList<>();
            } else {
                LOGGER.info("Trains DB found but JSON parsing is disabled; initializing empty train list.");
                trainList = new ArrayList<>();
            }
        } catch (IOException e) {
            LOGGER.log(Level.WARNING, "Failed to read trains DB, initializing empty list", e);
            trainList = new ArrayList<>();
        }
    }

    public List<Train> searchTrains(String source, String destination) {
        return trainList.stream().filter(train -> validTrain(train, source, destination)).collect(Collectors.toList());
    }

    public void addTrain(Train newTrain) {
        Optional<Train> existingTrain = trainList.stream()
                .filter(train -> train.getTrainId().equalsIgnoreCase(newTrain.getTrainId()))
                .findFirst();

        if (existingTrain.isPresent()) {
            updateTrain(newTrain);
        } else {
            trainList.add(newTrain);
            saveTrainListToFile();
        }
    }

    public void updateTrain(Train updatedTrain) {
        OptionalInt index = IntStream.range(0, trainList.size())
                .filter(i -> trainList.get(i).getTrainId().equalsIgnoreCase(updatedTrain.getTrainId()))
                .findFirst();

        if (index.isPresent()) {
            trainList.set(index.getAsInt(), updatedTrain);
            saveTrainListToFile();
        } else {
            addTrain(updatedTrain);
        }
    }

    private void saveTrainListToFile() {
        try {
            StringBuilder sb = new StringBuilder();
            sb.append("[");
            for (int i = 0; i < trainList.size(); i++) {
                Train t = trainList.get(i);
                sb.append("{");
                sb.append("\"train_id\":\"").append(escapeJson(t.getTrainId())).append("\"");
                sb.append(",\"train_no\":\"").append(escapeJson(t.getTrainNo())).append("\"");

                sb.append(",\"station_times\":{");
                Map<String, String> st = t.getStationTimes();
                if (st != null) {
                    int c = 0;
                    for (Map.Entry<String, String> e : st.entrySet()) {
                        if (c++ > 0) sb.append(",");
                        sb.append("\"").append(escapeJson(e.getKey())).append("\":\"").append(escapeJson(e.getValue())).append("\"");
                    }
                }
                sb.append("}");

                sb.append(",\"stations\":[");
                List<String> stations = t.getStations();
                if (stations != null) {
                    for (int j = 0; j < stations.size(); j++) {
                        if (j > 0) sb.append(",");
                        sb.append("\"").append(escapeJson(stations.get(j))).append("\"");
                    }
                }
                sb.append("]");

                sb.append(",\"seats\":[");
                List<List<Integer>> seats = t.getSeats();
                if (seats != null) {
                    for (int r = 0; r < seats.size(); r++) {
                        if (r > 0) sb.append(",");
                        sb.append("[");
                        List<Integer> row = seats.get(r);
                        for (int c = 0; c < row.size(); c++) {
                            if (c > 0) sb.append(",");
                            sb.append(row.get(c));
                        }
                        sb.append("]");
                    }
                }
                sb.append("]");

                sb.append("}");
                if (i < trainList.size() - 1) sb.append(",");
            }
            sb.append("]");

            Files.createDirectories(TRAIN_DB_PATH.getParent());
            Files.write(TRAIN_DB_PATH, sb.toString().getBytes(StandardCharsets.UTF_8));
        } catch (IOException e) {
            LOGGER.log(Level.SEVERE, "Failed to save trains DB", e);
        }
    }

    private String escapeJson(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\").replace("\"", "\\\"");
    }

    private boolean validTrain(Train train, String source, String destination) {
        List<String> stationOrder = train.getStations();

        int sourceIndex = stationOrder.indexOf(source.toLowerCase());
        int destinationIndex = stationOrder.indexOf(destination.toLowerCase());

        return sourceIndex != -1 && destinationIndex != -1 && sourceIndex < destinationIndex;
    }
}
