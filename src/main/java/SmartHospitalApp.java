import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Scanner;
import java.util.TreeMap;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.stream.Collectors;

public class SmartHospitalApp {
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd-MM-yyyy");
    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("hh:mm a");

    // Predefined doctor data
    private static final List<Doctor> DOCTORS = List.of(
            new Doctor(101, "Dr. Amit", "Cardiologist", 800),
            new Doctor(102, "Dr. Priya", "Dermatologist", 600),
            new Doctor(103, "Dr. Rahul", "Neurologist", 1000),
            new Doctor(104, "Dr. Neha", "Dentist", 500),
            new Doctor(105, "Dr. Karan", "Orthopedic", 700)
    );

    private static final Map<Integer, Doctor> DOCTOR_BY_ID = Map.of(
            101, DOCTORS.get(0),
            102, DOCTORS.get(1),
            103, DOCTORS.get(2),
            104, DOCTORS.get(3),
            105, DOCTORS.get(4)
    );

    private static final Map<Integer, Patient> PATIENTS = Map.of(
            201, new Patient(201, "Rahul"),
            202, new Patient(202, "Ananya"),
            203, new Patient(203, "Vivek"),
            204, new Patient(204, "Sneha"),
            205, new Patient(205, "Aarav")
    );

    private final Scanner scanner = new Scanner(System.in);
    private final List<Appointment> appointments = new ArrayList<>();
    private int nextAppointmentId = 5001;

    public static void main(String[] args) {
        new SmartHospitalApp().run();
    }

    private void run() {
        boolean running = true;
        while (running) {
            printMenu();
            int choice = readInt("Enter your choice: ");

            switch (choice) {
                case 1 -> displayAllDoctors();
                case 2 -> searchDoctorBySpecialization();
                case 3 -> searchPatientById();
                case 4 -> bookAppointment();
                case 5 -> displayAllAppointments();
                case 6 -> searchAppointmentById();
                case 7 -> cancelAppointment();
                case 8 -> displayTodaysAppointments();
                case 9 -> generateHospitalReport();
                case 10 -> generateAsyncReport();
                case 11 -> {
                    System.out.println("Thank you for using Hospital Appointment Management.");
                    running = false;
                }
                case 12 -> filterDoctorsAbove600();
                case 13 -> sortDoctorsByFee();
                default -> System.out.println("Invalid choice. Please select 1 to 13.");
            }
        }
    }

    private void printMenu() {
        System.out.println("""
                HOSPITAL APPOINTMENT MANAGEMENT
                1.  Display All Doctors
                2.  Search Doctor By Specialization
                3.  Search Patient By ID
                4.  Book Appointment
                5.  Display All Appointments
                6.  Search Appointment By ID
                7.  Cancel Appointment
                8.  Display Today's Appointments
                9.  Generate Hospital Report
                10. Generate Async Report
                11. Exit
                12. Filter Doctors With Fee Above Rs.600
                13. Sort Doctors By Consultation Fee
                """);
    }

    // MODULE 1: DOCTOR AND PATIENT MANAGEMENT
    private void displayAllDoctors() {
        System.out.println("\nALL DOCTORS");
        Consumer<Doctor> printer = doctor -> System.out.println(formatDoctor(doctor));
        DOCTORS.forEach(printer);
    }

    private void searchDoctorBySpecialization() {
        String specialization = readLine("Enter specialization: ");
        if (specialization.isBlank()) {
            System.out.println("Specialization cannot be blank.");
            return;
        }

        Predicate<Doctor> matchesSpecialization = doctor ->
                doctor.specialization().equalsIgnoreCase(specialization);
        Function<Doctor, String> formatter = this::formatDoctor;

        List<String> matches = DOCTORS.stream()
                .filter(matchesSpecialization)
                .map(formatter)
                .toList();

        if (matches.isEmpty()) {
            System.out.println("No doctor found for specialization: " + specialization);
        } else {
            System.out.println("\nDoctors in " + specialization + ":");
            matches.forEach(System.out::println);
        }
    }

    private void searchPatientById() {
        int patientId = readInt("Enter Patient ID: ");
        Optional<Patient> patient = Optional.ofNullable(PATIENTS.get(patientId));
        patient.ifPresentOrElse(
                value -> System.out.printf("Patient ID: %d | Name: %s%n", value.id(), value.name()),
                () -> System.out.println("Patient not found.")
        );
    }

    private void filterDoctorsAbove600() {
        System.out.println("\nDOCTORS WITH FEE ABOVE Rs.600");
        DOCTORS.stream()
                .filter(doctor -> doctor.fee() > 600)
                .map(this::formatDoctor)
                .forEach(System.out::println);
    }

    private void sortDoctorsByFee() {
        System.out.println("\nDOCTORS SORTED BY FEE (LOW TO HIGH)");
        DOCTORS.stream()
                .sorted(Comparator.comparingInt(Doctor::fee))
                .map(this::formatDoctor)
                .forEach(System.out::println);
    }

    private String formatDoctor(Doctor doctor) {
        return String.format("ID: %-3d | %-10s | %-15s | Fee: Rs.%d",
                doctor.id(), doctor.name(), doctor.specialization(), doctor.fee());
    }

    // MODULE 2: APPOINTMENT BOOKING AND MANAGEMENT
    private void bookAppointment() {
        System.out.println("\nBOOK APPOINTMENT");
        int patientId = readInt("Enter Patient ID: ");
        int doctorId = readInt("Enter Doctor ID: ");

        Optional<Patient> patient = Optional.ofNullable(PATIENTS.get(patientId));
        Optional<Doctor> doctor = Optional.ofNullable(DOCTOR_BY_ID.get(doctorId));

        if (patient.isEmpty()) {
            System.out.println("Invalid Patient ID.");
            return;
        }
        if (doctor.isEmpty()) {
            System.out.println("Invalid Doctor ID.");
            return;
        }

        LocalDate date;
        LocalTime time;
        try {
            date = LocalDate.parse(readLine("Enter Date (yyyy-MM-dd): "));
            time = LocalTime.parse(readLine("Enter Time (HH:mm): "));
        } catch (DateTimeParseException exception) {
            System.out.println("Invalid date or time. Use yyyy-MM-dd and HH:mm.");
            return;
        }

        BookingResult result = createBooking(patient.get(), doctor.get(), date, time);
        // Pattern matching with a sealed interface (Java 21).
        switch (result) {
            case BookingSuccess success -> printBookingConfirmation(success.appointment());
            case BookingFailure failure -> System.out.println("Booking failed: " + failure.message());
        }
    }

    private BookingResult createBooking(Patient patient, Doctor doctor,
                                        LocalDate date, LocalTime time) {
        boolean duplicate = appointments.stream().anyMatch(appointment ->
                appointment.doctorId() == doctor.id()
                        && appointment.date().equals(date)
                        && appointment.time().equals(time)
                        && appointment.status() == AppointmentStatus.BOOKED);

        if (duplicate) {
            return new BookingFailure("This doctor already has a booked appointment at that date and time.");
        }

        Appointment appointment = new Appointment(
                nextAppointmentId++, patient.id(), patient.name(), doctor.id(), doctor.name(),
                date, time, doctor.fee(), AppointmentStatus.BOOKED
        );
        appointments.add(appointment);
        return new BookingSuccess(appointment);
    }

    private void printBookingConfirmation(Appointment appointment) {
        System.out.println("\nCONFIRMATION");
        System.out.println("Appointment ID : " + appointment.appointmentId());
        System.out.println("Patient Name   : " + appointment.patientName());
        System.out.println("Doctor Name    : " + appointment.doctorName());
        System.out.println("Appointment    : " + appointment.date().format(DATE_FORMAT));
        System.out.println("Time           : " + appointment.time().format(TIME_FORMAT));
        System.out.println("Consultation Fee: Rs." + appointment.fee());
        System.out.println("Status         : " + statusText(appointment.status()));
        System.out.println("\nAppointment booked successfully!");
    }

    private void displayAllAppointments() {
        System.out.println("\nALL APPOINTMENTS");
        if (appointments.isEmpty()) {
            System.out.println("No appointments found.");
            return;
        }
        appointments.forEach(this::printAppointment);
    }

    private void searchAppointmentById() {
        int appointmentId = readInt("Enter Appointment ID: ");
        Optional<Appointment> appointment = appointments.stream()
                .filter(value -> value.appointmentId() == appointmentId)
                .findFirst();
        appointment.ifPresentOrElse(
                this::printAppointment,
                () -> System.out.println("Appointment not found.")
        );
    }

    private void cancelAppointment() {
        int appointmentId = readInt("Enter Appointment ID to cancel: ");
        for (int index = 0; index < appointments.size(); index++) {
            Appointment current = appointments.get(index);
            if (current.appointmentId() == appointmentId) {
                if (current.status() == AppointmentStatus.CANCELLED) {
                    System.out.println("Appointment is already cancelled.");
                } else {
                    appointments.set(index, current.withStatus(AppointmentStatus.CANCELLED));
                    System.out.println("Appointment cancelled successfully.");
                }
                return;
            }
        }
        System.out.println("Appointment not found.");
    }

    private void displayTodaysAppointments() {
        Supplier<LocalDate> todaySupplier = LocalDate::now;
        LocalDate today = todaySupplier.get();
        System.out.println("\nTODAY'S APPOINTMENTS (" + today + ")");

        List<Appointment> todays = appointments.stream()
                .filter(appointment -> appointment.date().equals(today)
                        && appointment.status() == AppointmentStatus.BOOKED)
                .toList();

        if (todays.isEmpty()) {
            System.out.println("No booked appointments scheduled for today.");
        } else {
            todays.forEach(this::printAppointment);
        }
    }

    private void printAppointment(Appointment appointment) {
        System.out.printf(
                "Appointment ID: %d | Patient: %s (%d) | Doctor: %s (%d) | Date: %s | Time: %s | Fee: Rs.%d | Status: %s%n",
                appointment.appointmentId(), appointment.patientName(), appointment.patientId(),
                appointment.doctorName(), appointment.doctorId(),
                appointment.date().format(DATE_FORMAT), appointment.time().format(TIME_FORMAT),
                appointment.fee(), statusText(appointment.status())
        );
    }

    private String statusText(AppointmentStatus status) {
        // Switch expression.
        return switch (status) {
            case BOOKED -> "BOOKED";
            case CANCELLED -> "CANCELLED";
        };
    }

    // MODULE 3: HOSPITAL ANALYTICS AND ASYNC REPORT
    private void generateHospitalReport() {
        List<Appointment> snapshot = List.copyOf(appointments);
        AppointmentStats stats = calculateStatistics(snapshot);
        long revenue = calculateRevenue(snapshot);
        printReport(stats, revenue);
    }

    private AppointmentStats calculateStatistics(List<Appointment> source) {
        long total = source.size();
        long booked = source.stream()
                .filter(appointment -> appointment.status() == AppointmentStatus.BOOKED)
                .count();
        long cancelled = source.stream()
                .filter(appointment -> appointment.status() == AppointmentStatus.CANCELLED)
                .count();

        // Counts include all appointment records, including cancelled records.
        Map<String, Long> doctorWise = source.stream()
                .collect(Collectors.groupingBy(
                        Appointment::doctorName,
                        TreeMap::new,
                        Collectors.counting()
                ));

        var highest = doctorWise.entrySet().stream()
                .max(Map.Entry.comparingByValue());
        String topDoctor = highest.map(Map.Entry::getKey).orElse("N/A");
        long topDoctorCount = highest.map(Map.Entry::getValue).orElse(0L);

        return new AppointmentStats(total, booked, cancelled, doctorWise, topDoctor, topDoctorCount);
    }

    private long calculateRevenue(List<Appointment> source) {
        return source.stream()
                .filter(appointment -> appointment.status() == AppointmentStatus.BOOKED)
                .mapToLong(Appointment::fee)
                .sum();
    }

    private void printReport(AppointmentStats stats, long revenue) {
        System.out.println("\nHOSPITAL REPORT");
        System.out.println("Total Appointments     : " + stats.total());
        System.out.println("Booked Appointments    : " + stats.booked());
        System.out.println("Cancelled Appointments : " + stats.cancelled());
        System.out.println("Total Revenue          : Rs." + revenue);
        System.out.println("\nDoctor Wise Appointments:");
        DOCTORS.forEach(doctor -> System.out.printf("%-12s : %d%n",
                doctor.name(), stats.doctorWise().getOrDefault(doctor.name(), 0L)));

        if (stats.topDoctorCount() > 0) {
            System.out.printf("Doctor With Highest Appointments: %s (%d)%n",
                    stats.topDoctor(), stats.topDoctorCount());
        } else {
            System.out.println("Doctor With Highest Appointments: N/A");
        }
        System.out.println("\nReport Generated Successfully!");
    }

    private void generateAsyncReport() {
        System.out.println("\nGenerating report asynchronously...");
        List<Appointment> snapshot = List.copyOf(appointments);
        ExecutorService executor = Executors.newFixedThreadPool(2);

        try {
            Callable<AppointmentStats> statisticsTask = () -> calculateStatistics(snapshot);
            Future<AppointmentStats> statisticsFuture = executor.submit(statisticsTask);

            CompletableFuture<String> revenueFuture = CompletableFuture
                    .supplyAsync(() -> calculateRevenue(snapshot), executor)
                    .thenApply(revenue -> "Total Revenue (booked appointments): Rs." + revenue);

            AppointmentStats stats = statisticsFuture.get();
            revenueFuture.thenAccept(revenueLine -> {
                System.out.println("\nASYNC HOSPITAL REPORT");
                printStatisticsOnly(stats);
                System.out.println(revenueLine);
                System.out.println("\nAsync report generated successfully!");
            }).join();
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            System.out.println("Report generation was interrupted.");
        } catch (ExecutionException | CompletionException exception) {
            System.out.println("Could not generate async report: " + exception.getMessage());
        } finally {
            executor.shutdown();
        }
    }

    private void printStatisticsOnly(AppointmentStats stats) {
        System.out.println("Total Appointments     : " + stats.total());
        System.out.println("Booked Appointments    : " + stats.booked());
        System.out.println("Cancelled Appointments : " + stats.cancelled());
        System.out.println("Doctor Wise Appointments:");
        DOCTORS.forEach(doctor -> System.out.printf("%-12s : %d%n",
                doctor.name(), stats.doctorWise().getOrDefault(doctor.name(), 0L)));
        System.out.println("Doctor With Highest Appointments: " + stats.topDoctor()
                + " (" + stats.topDoctorCount() + ")");
    }

    private int readInt(String prompt) {
        while (true) {
            System.out.print(prompt);
            String input = scanner.nextLine().strip();
            try {
                return Integer.parseInt(input);
            } catch (NumberFormatException exception) {
                System.out.println("Please enter a valid whole number.");
            }
        }
    }

    private String readLine(String prompt) {
        System.out.print(prompt);
        return scanner.nextLine().strip();
    }

    // Java records keep these data models concise and immutable.
    private record Doctor(int id, String name, String specialization, int fee) { }

    private record Patient(int id, String name) { }

    private enum AppointmentStatus { BOOKED, CANCELLED }

    private record Appointment(
            int appointmentId,
            int patientId,
            String patientName,
            int doctorId,
            String doctorName,
            LocalDate date,
            LocalTime time,
            int fee,
            AppointmentStatus status
    ) {
        private Appointment withStatus(AppointmentStatus newStatus) {
            return new Appointment(appointmentId, patientId, patientName, doctorId,
                    doctorName, date, time, fee, newStatus);
        }
    }

    private record AppointmentStats(
            long total,
            long booked,
            long cancelled,
            Map<String, Long> doctorWise,
            String topDoctor,
            long topDoctorCount
    ) { }

    private sealed interface BookingResult permits BookingSuccess, BookingFailure { }

    private record BookingSuccess(Appointment appointment) implements BookingResult { }

    private record BookingFailure(String message) implements BookingResult { }
}
