package com.hospital.appointment.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class PatientDTO {

    private String id;
    private String firstName;
    private String lastName;
    private String email;
    private String phone;
    private String bloodType;
    private String medicalHistory;
}