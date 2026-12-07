package ma.enset.ebank.chatbot.web;

import lombok.AllArgsConstructor;
import ma.enset.ebank.chatbot.agents.EbankAgent;
import ma.enset.ebank.chatbot.dtos.ChatRequestDTO;
import ma.enset.ebank.chatbot.dtos.ChatResponseDTO;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/chat")
@AllArgsConstructor
public class ChatController {
    private final EbankAgent agent;

    @PostMapping
    public ChatResponseDTO chat(@RequestBody ChatRequestDTO request) {
        String conversationId = request.conversationId() == null ? "default" : request.conversationId();
        return new ChatResponseDTO(conversationId, agent.ask(conversationId, request.message()));
    }

    @GetMapping("/ask")
    public String ask(@RequestParam String question, @RequestParam(defaultValue = "default") String conversationId) {
        return agent.ask(conversationId, question);
    }

    // Outils MCP decouverts aupres des serveurs (utile pour verifier la connexion)
    @GetMapping("/tools")
    public List<String> tools() {
        return agent.toolNames();
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<String> exceptionHandler(Exception exception) {
        return ResponseEntity.internalServerError().body(exception.getMessage());
    }
}
