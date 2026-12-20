package com.drivewise.web;

import com.drivewise.domain.StudyDocument;
import com.drivewise.exception.NotFoundException;
import com.drivewise.rag.DocumentService;
import com.drivewise.security.AppUserDetails;
import com.drivewise.service.UserService;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.nio.charset.StandardCharsets;

/** Study material: everyone can read ready documents; instructors and admins upload and delete them. */
@Controller
public class DocumentController {

    private final DocumentService documents;
    private final UserService users;

    public DocumentController(DocumentService documents, UserService users) {
        this.documents = documents;
        this.users = users;
    }

    @GetMapping("/documents")
    public String list(@AuthenticationPrincipal AppUserDetails me, Model model) {
        model.addAttribute("documents", me.canTeach() ? documents.listAll() : documents.listReady());
        return "documents/list";
    }

    @PostMapping("/documents")
    public String upload(@RequestParam("file") MultipartFile file, @RequestParam(required = false) String title,
                         @RequestParam(required = false) String description,
                         @AuthenticationPrincipal AppUserDetails me, RedirectAttributes redirect) {
        StudyDocument doc = documents.upload(file, title, description, users.get(me.getId()));
        if (doc.isReady()) {
            redirect.addFlashAttribute("success", "\"" + doc.getTitle() + "\" is ready (" + doc.getPageCount()
                    + " pages). The AI assistant can now answer questions from it.");
        } else {
            redirect.addFlashAttribute("error", "\"" + doc.getTitle() + "\" could not be processed. " + doc.getErrorMessage());
        }
        return "redirect:/documents";
    }

    @PostMapping("/documents/{id}/delete")
    public String delete(@PathVariable Long id, RedirectAttributes redirect) {
        String title = documents.get(id).getTitle();
        documents.delete(id);
        redirect.addFlashAttribute("success", "\"" + title + "\" was deleted and removed from the AI assistant.");
        return "redirect:/documents";
    }

    /** Opens the PDF in the browser. Source links add #page=N so the PDF opens at the cited page. */
    @GetMapping("/documents/{id}/file")
    public ResponseEntity<Resource> file(@PathVariable Long id, @AuthenticationPrincipal AppUserDetails me) {
        StudyDocument doc = documents.get(id);
        if (!doc.isReady() && !me.canTeach()) {
            throw new NotFoundException("Document not found");
        }
        byte[] content = documents.content(doc).orElseThrow(() -> new NotFoundException(
                "The original PDF of \"" + doc.getTitle() + "\" is no longer available. "
                        + "The AI assistant can still answer questions from its text."));
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.inline()
                        .filename(doc.getOriginalFilename(), StandardCharsets.UTF_8).build().toString())
                .header("X-Content-Type-Options", "nosniff")
                .body(new ByteArrayResource(content));
    }
}
