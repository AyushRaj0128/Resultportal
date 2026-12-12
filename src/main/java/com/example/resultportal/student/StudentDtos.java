package com.example.resultportal.student;

import jakarta.validation.constraints.*;
import java.time.LocalDate;

public class StudentDtos {
    public record StudentDto(
            Long id, Long userId, String email, Long programId, String programCode, String programName,
            String rollNumber, String firstName, String lastName, LocalDate dateOfBirth, Gender gender,
            String phone, String address, String guardianName, String guardianPhone,
            int admissionYear, int currentSemester, StudentStatus status
    ) {
        public static StudentDto from(Student s) {
            return new StudentDto(
                    s.getId(), s.getUser().getId(), s.getUser().getEmail(),
                    s.getProgram().getId(), s.getProgram().getCode(), s.getProgram().getName(),
                    s.getRollNumber(), s.getFirstName(), s.getLastName(), s.getDateOfBirth(), s.getGender(),
                    s.getPhone(), s.getAddress(), s.getGuardianName(), s.getGuardianPhone(),
                    s.getAdmissionYear(), s.getCurrentSemester(), s.getStatus()
            );
        }
    }

    public record CreateStudentRequest(
            @NotBlank @Email @Size(max = 150) String email,
            @NotNull Long programId,
            @NotBlank @Pattern(regexp = "^[A-Za-z0-9\\-_]{2,30}$", message = "Roll number must be alphanumeric") String rollNumber,
            @NotBlank @Size(max = 60) String firstName,
            @NotBlank @Size(max = 60) String lastName,
            @NotNull @Past LocalDate dateOfBirth,
            @NotNull Gender gender,
            @Pattern(regexp = "^(\\+?\\d{10,15})?$", message = "Phone must be 10-15 digits") String phone,
            @Size(max = 255) String address,
            @Size(max = 120) String guardianName,
            @Pattern(regexp = "^(\\+?\\d{10,15})?$", message = "Guardian phone must be 10-15 digits") String guardianPhone,
            @Min(1980) @Max(2100) int admissionYear,
            @Min(1) @Max(12) int currentSemester
    ) {}

    public record UpdateStudentRequest(
            @NotNull Long programId,
            @NotBlank @Size(max = 60) String firstName,
            @NotBlank @Size(max = 60) String lastName,
            @NotNull @Past LocalDate dateOfBirth,
            @NotNull Gender gender,
            @Pattern(regexp = "^(\\+?\\d{10,15})?$", message = "Phone must be 10-15 digits") String phone,
            @Size(max = 255) String address,
            @Size(max = 120) String guardianName,
            @Pattern(regexp = "^(\\+?\\d{10,15})?$", message = "Guardian phone must be 10-15 digits") String guardianPhone,
            @Min(1) @Max(12) int currentSemester,
            @NotNull StudentStatus status
    ) {}
}
