package com.hospital.appointment.controller;

import com.hospital.appointment.client.PatientClient;
import com.hospital.appointment.dto.PatientDTO;
import com.hospital.appointment.entity.Appointment;
import com.hospital.appointment.repository.AppointmentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/appointments")
@RequiredArgsConstructor
@Slf4j
public class AppointmentController {

    private final AppointmentRepository appointmentRepository;
    private final PatientClient patientClient;

    /**
     * POST /api/appointments
     * Crée un rendez-vous et récupère les infos du patient via Feign
     */
    @PostMapping
    public ResponseEntity<?> createAppointment(@RequestBody Appointment appointment) {
        log.info("Creating appointment for patient ID: {}", appointment.getPatientId());

        // CHECK : if id is provided and already exists → reject
        if (appointment.getId() != null && appointmentRepository.existsById(appointment.getId())) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body("Appointment with ID " + appointment.getId() + " already exists. Use PUT to update.");
        }

        // Save appointment
        Appointment savedAppointment = appointmentRepository.save(appointment);

        // Get patient info via Feign
        PatientDTO patientInfo = null;
        String patientStatus = "Patient information retrieved successfully";

        try {
            patientInfo = patientClient.getPatientById(appointment.getPatientId());
            log.info("Patient info retrieved: {} {}", patientInfo.getFirstName(), patientInfo.getLastName());
        } catch (Exception e) {
            log.error("Failed to retrieve patient info: {}", e.getMessage());
            patientStatus = "Patient information unavailable - Patient Service might be down";
        }

        // Build response
        Map<String, Object> response = new HashMap<>();
        response.put("appointment", savedAppointment);
        response.put("patientInfo", patientInfo != null ? patientInfo : "Patient info not available");
        response.put("patientStatus", patientStatus);

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    /**
     * GET /api/appointments
     * Retourne tous les rendez-vous
     */
    @GetMapping
    public ResponseEntity<List<Appointment>> getAllAppointments() {
        log.info("Fetching all appointments");
        List<Appointment> appointments = appointmentRepository.findAll();
        return ResponseEntity.ok(appointments);
    }

    /**
     * GET /api/appointments/{id}
     * Retourne un rendez-vous par son ID
     */
    @GetMapping("/{id}")
    public ResponseEntity<?> getAppointmentById(@PathVariable Long id) {
        log.info("Fetching appointment with ID: {}", id);

        return appointmentRepository.findById(id)
                .map(appointment -> {
                    // Essaye de récupérer les infos du patient
                    Map<String, Object> response = new HashMap<>();
                    response.put("appointment", appointment);

                    try {
                        PatientDTO patientInfo = patientClient.getPatientById(appointment.getPatientId());
                        response.put("patientInfo", patientInfo);
                    } catch (Exception e) {
                        log.warn("Could not fetch patient info: {}", e.getMessage());
                        response.put("patientInfo", "Patient info not available");
                    }

                    return ResponseEntity.ok(response);
                })
                .orElse(ResponseEntity.notFound().build());
    }

    // GET /api/appointments/doctor/{doctorName}
    @GetMapping("/doctor/{doctorName}")
    public ResponseEntity<List<Appointment>> getByDoctor(@PathVariable String doctorName) {
        return ResponseEntity.ok(appointmentRepository.findByDoctorName(doctorName));
    }

    // GET /api/appointments/status/{status}
    @GetMapping("/status/{status}")
    public ResponseEntity<List<Appointment>> getByStatus(@PathVariable String status) {
        return ResponseEntity.ok(appointmentRepository.findByStatus(status));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteAppointment(@PathVariable Long id) {
        if (!appointmentRepository.existsById(id)) {
            return ResponseEntity.notFound().build();
        }
        appointmentRepository.deleteById(id);
        return ResponseEntity.ok("Appointment deleted successfully");
    }

    @PutMapping("/{id}")
    public ResponseEntity<?> updateAppointment(@PathVariable Long id,
                                               @RequestBody Appointment updated) {
        return appointmentRepository.findById(id)
                .map(existing -> {
                    existing.setPatientId(updated.getPatientId()); // ← ADD THIS
                    existing.setDoctorName(updated.getDoctorName());
                    existing.setAppointmentDate(updated.getAppointmentDate());
                    existing.setReason(updated.getReason());
                    existing.setStatus(updated.getStatus());
                    return ResponseEntity.ok(appointmentRepository.save(existing));
                })
                .orElse(ResponseEntity.notFound().build());
    }


}