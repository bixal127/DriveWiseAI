package com.drivewise.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Student self-registration, and the base for accounts created by the administrator. */
public class SignupForm {

    @NotBlank(message = "Please enter your full name")
    @Size(max = 100)
    private String fullName;

    @NotBlank(message = "Please choose a username")
    @Pattern(regexp = "[A-Za-z0-9._-]{3,50}", message = "3-50 letters, numbers, dots, dashes or underscores")
    private String username;

    @NotBlank(message = "Please enter your email")
    @Email(message = "Please enter a valid email")
    @Size(max = 150)
    private String email;

    @Pattern(regexp = "^$|[0-9+ -]{7,20}", message = "Please enter a valid phone number")
    private String phone;

    @NotBlank(message = "Please choose a password")
    @Size(min = 8, max = 72, message = "Use 8 to 72 characters")
    private String password;

    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
}
