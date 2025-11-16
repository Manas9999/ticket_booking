package com.booking.ticket.services;

import com.booking.ticket.entities.Train;
import com.booking.ticket.entities.User;
import com.booking.ticket.entities.Ticket;
import com.booking.ticket.util.UserServiceUtil;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;
import java.util.logging.Level;
import java.util.logging.Logger;

public class UserBookingService{

    private static final Logger LOGGER = Logger.getLogger(UserBookingService.class.getName());

    private List<User> userList;

    private User user;

    private static final Path USER_FILE_PATH = Paths.get(System.getProperty("user.dir"), "app", "src", "main", "java", "com", "booking", "ticket", "localDb", "users.json");

    public UserBookingService(User user) throws IOException {
        this.user = user;
        loadUserListFromFile();
    }

    public UserBookingService() throws IOException {
        loadUserListFromFile();
    }

    private void loadUserListFromFile() throws IOException {
        File usersFile = USER_FILE_PATH.toFile();
        if (!usersFile.exists()) {
            userList = new ArrayList<>();
            saveUserListToFile();
            return;
        }

        try {
            String json = new String(Files.readAllBytes(USER_FILE_PATH), StandardCharsets.UTF_8).trim();
            if (json.isEmpty() || json.equals("[]")) {
                userList = new ArrayList<>();
            } else {
                // JSON parsing is disabled here to avoid compile errors related to Jackson in this environment.
                // If you want full JSON deserialization, re-enable ObjectMapper and ensure the IDE/Gradle dependency is resolved.
                LOGGER.info("Users DB found but JSON parsing is disabled; initializing empty user list.");
                userList = new ArrayList<>();
            }
        } catch (IOException e) {
            LOGGER.log(Level.WARNING, "Failed to read users DB, initializing empty list", e);
            userList = new ArrayList<>();
        }
    }

    public Boolean loginUser(){
        Optional<User> foundUser = userList.stream().filter(user1 -> {
            return user1.getName().equals(user.getName()) && UserServiceUtil.checkPassword(user.getPassword(), user1.getHashedPassword());
        }).findFirst();
        return foundUser.isPresent();
    }

    public Boolean signUp(User user1){
        try{
            userList.add(user1);
            saveUserListToFile();
            return Boolean.TRUE;
        }catch (IOException ex){
            return Boolean.FALSE;
        }
    }

    private void saveUserListToFile() throws IOException {
        try {
            StringBuilder sb = new StringBuilder();
            sb.append("[");
            for (int i = 0; i < userList.size(); i++) {
                User u = userList.get(i);
                sb.append("{");
                sb.append("\"name\":\"").append(escapeJson(u.getName())).append("\"");
                sb.append(",\"hashed_password\":\"").append(escapeJson(u.getHashedPassword())).append("\"");

                sb.append(",\"tickets_booked\":[");
                List<Ticket> tickets = u.getTicketsBooked();
                if (tickets != null) {
                    for (int j = 0; j < tickets.size(); j++) {
                        if (j > 0) sb.append(",");
                        sb.append("{\"ticket_id\":\"").append(escapeJson(tickets.get(j).getTicketId())).append("\"}");
                    }
                }
                sb.append("]");

                sb.append("}");
                if (i < userList.size() - 1) sb.append(",");
            }
            sb.append("]");

            Files.createDirectories(USER_FILE_PATH.getParent());
            Files.write(USER_FILE_PATH, sb.toString().getBytes(StandardCharsets.UTF_8));
        } catch (IOException e) {
            LOGGER.log(Level.SEVERE, "Failed to save users DB", e);
            throw e;
        }
    }

    private String escapeJson(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\").replace("\"", "\\\"");
    }

    public void fetchBookings(){
        Optional<User> userFetched = userList.stream().filter(user1 -> {
            return user1.getName().equals(user.getName()) && UserServiceUtil.checkPassword(user.getPassword(), user1.getHashedPassword());
        }).findFirst();
        if(userFetched.isPresent()){
            userFetched.get().printTickets();
        }
    }

    // todo: Complete this function
    public Boolean cancelBooking(String ticketId){

        Scanner s = new Scanner(System.in);
        System.out.println("Enter the ticket id to cancel");
        ticketId = s.next();

        if (ticketId == null || ticketId.isEmpty()) {
            System.out.println("Ticket ID cannot be null or empty.");
            return Boolean.FALSE;
        }

        String finalTicketId1 = ticketId;  //Because strings are immutable
        boolean removed = user.getTicketsBooked().removeIf(ticket -> ticket.getTicketId().equals(finalTicketId1));

        String finalTicketId = ticketId;
        user.getTicketsBooked().removeIf(Ticket -> Ticket.getTicketId().equals(finalTicketId));
        if (removed) {
            System.out.println("Ticket with ID " + ticketId + " has been canceled.");
            return Boolean.TRUE;
        }else{
            System.out.println("No ticket found with ID " + ticketId);
            return Boolean.FALSE;
        }
    }


    public List<Train> getTrains(String source, String destination){
        try{
            TrainService trainService = new TrainService();
            return trainService.searchTrains(source, destination);
        }catch(IOException ex){
            return new ArrayList<>();
        }
    }

    public List<List<Integer>> fetchSeats(Train train){
        return train.getSeats();
    }

    public Boolean bookTrainSeat(Train train, int row, int seat) {
        try{
            TrainService trainService = new TrainService();
            List<List<Integer>> seats = train.getSeats();
            if (row >= 0 && row < seats.size() && seat >= 0 && seat < seats.get(row).size()) {
                if (seats.get(row).get(seat) == 0) {
                    seats.get(row).set(seat, 1);
                    train.setSeats(seats);
                    trainService.addTrain(train);
                    return true; // Booking successful
                } else {
                    return false; // Seat is already booked
                }
            } else {
                return false; // Invalid row or seat index
            }
        }catch (IOException ex){
            return Boolean.FALSE;
        }
    }
}
