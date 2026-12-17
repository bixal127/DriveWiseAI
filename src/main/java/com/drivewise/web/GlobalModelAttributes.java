package com.drivewise.web;

import com.drivewise.security.AppUserDetails;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

/** Values every page needs: the signed-in user and the current path (for highlighting the navigation). */
@ControllerAdvice(annotations = org.springframework.stereotype.Controller.class)
public class GlobalModelAttributes {

    @ModelAttribute("me")
    public AppUserDetails me(@AuthenticationPrincipal AppUserDetails me) {
        return me;
    }

    @ModelAttribute("optionKeys")
    public java.util.List<String> optionKeys() {
        return com.drivewise.domain.Question.OPTION_KEYS;
    }

    @ModelAttribute("currentPath")
    public String currentPath(HttpServletRequest request) {
        return request.getRequestURI();
    }
}
