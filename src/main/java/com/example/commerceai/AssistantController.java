package com.example.commerceai;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.web.bind.annotation.*;
@RestController
@RequestMapping("/api/assistant")
class AssistantController {
  private final AssistantService service;
  AssistantController(AssistantService service) { this.service = service; }
  record AskRequest(@NotBlank @Size(max=4000) String question) {}
  record AskResponse(String answer) {}
  @PostMapping("/ask") AskResponse ask(@Valid @RequestBody AskRequest r) {
    return new AskResponse(service.ask(r.question()));
  }
  @PostMapping("/intent") ProductIntent intent(@Valid @RequestBody AskRequest r) {
    return service.intent(r.question());
  }
  @PostMapping("/commerce") AskResponse commerce(@Valid @RequestBody AskRequest r) {
    return new AskResponse(service.commerce(r.question()));
  }
}
