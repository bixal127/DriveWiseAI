package com.drivewise.web;

import com.drivewise.dto.SignupForm;
import com.drivewise.exception.BusinessException;
import com.drivewise.security.AppUserDetails;
import com.drivewise.service.UserService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class AuthController {

    private final UserService users;

    public AuthController(UserService users) {
        this.users = users;
    }

    @GetMapping("/")
    public String root(@AuthenticationPrincipal AppUserDetails me) {
        // Visitors who are not signed in see a page that explains what DriveWise AI is.
        return me == null ? "landing" : "redirect:/home";
    }

    /** The same explanation page, reachable when signed in (from the account menu). */
    @GetMapping("/about")
    public String about() {
        return "landing";
    }

    @GetMapping("/login")
    public String login(@AuthenticationPrincipal AppUserDetails me) {
        return me == null ? "auth/login" : "redirect:/home";
    }

    @GetMapping("/signup")
    public String signupForm(Model model) {
        model.addAttribute("form", new SignupForm());
        return "auth/signup";
    }

    @PostMapping("/signup")
    public String signup(@Valid @ModelAttribute("form") SignupForm form, BindingResult result, Model model,
                         RedirectAttributes redirect) {
        if (result.hasErrors()) {
            return "auth/signup";
        }
        try {
            users.registerStudent(form);
        } catch (BusinessException e) {
            model.addAttribute("error", e.getMessage());
            return "auth/signup";
        }
        redirect.addFlashAttribute("success", "Account created. You can sign in now.");
        return "redirect:/login";
    }
}
