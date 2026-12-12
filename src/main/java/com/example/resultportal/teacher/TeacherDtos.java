package com.example.resultportal.teacher;

import jakarta.validation.constraints.*;

public class TeacherDtos {
    public record TeacherDto(
            Long id, Long userId, String email, Long departmentId, String departmentCode,
            String employeeId, String firstName, String lastName, String phone, String designation
    ) {
        public static TeacherDto from(Teacher t) {
            return new TeacherDto(
                    t.getId(), t.getUser().getId(), t.getUser().getEmail(),
                    t.getDepartment().getId(), t.getDepartment().getCode(),
                    t.getEmployeeId(), t.getFirstName(), t.getLastName(), t.getPhone(), t.getDesignation()
            );
        }
    }

    public record CreateTeacherRequest(
            @NotBlank @Email @Size(max = 150) String email,
            @NotBlank @Pattern(regexp = "^(?=.*[A-Za-z])(?=.*\\d).{8,}$") String password,
            @NotNull Long departmentId,
            @NotBlank @Size(max = 30) String employeeId,
            @NotBlank @Size(max = 60) String firstName,
            @NotBlank @Size(max = 60) String lastName,
            @Pattern(regexp = "^\\+?\\d{10,15}$", message = "Phone must be 10-15 digits") String phone,
            @Size(max = 60) String designation
    ) {}

    public record UpdateTeacherRequest(
            @NotNull Long departmentId,
            @NotBlank @Size(max = 60) String firstName,
            @NotBlank @Size(max = 60) String lastName,
            @Pattern(regexp = "^\\+?\\d{10,15}$", message = "Phone must be 10-15 digits") String phone,
            @Size(max = 60) String designation
    ) {}
}
