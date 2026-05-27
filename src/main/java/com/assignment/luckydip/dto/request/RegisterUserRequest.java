package com.assignment.luckydip.dto.request;

import com.assignment.luckydip.enums.ProfessionType;
import com.assignment.luckydip.enums.SalaryRange;
import jakarta.validation.constraints.*;
import lombok.Data;

@Data
public class RegisterUserRequest {

    @NotBlank(message = "aadhaarId is required")
    @Pattern(regexp = "\\d{12}", message = "aadhaarId must be exactly 12 digits")
    private String aadhaarId;

    @NotBlank(message = "name is required")
    private String name;

    @NotBlank(message = "email is required")
    @Email(message = "email must be valid")
    private String email;

    @NotBlank(message = "mobile is required")
    @Pattern(regexp = "\\d{10}", message = "mobile must be 10 digits")
    private String mobile;

    @NotNull(message = "age is required")
    @Min(value = 18, message = "age must be at least 18")
    private Integer age;

    @NotNull(message = "professionType is required")
    private ProfessionType professionType;

    @NotNull(message = "salaryRange is required")
    private SalaryRange salaryRange;
}
