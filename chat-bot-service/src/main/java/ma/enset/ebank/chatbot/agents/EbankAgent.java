package ma.enset.ebank.chatbot.agents;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.List;

/**
 * Agent conversationnel : le LLM choisit lui-meme les outils MCP a appeler
 * (exposes par beneficiary-service et transfer-service) pour repondre.
 */
@Service
public class EbankAgent {
    private static final String SYSTEM_PROMPT = """
            Tu es l'assistant virtuel d'une banque marocaine. Tu aides le client a consulter
            ses beneficiaires et ses virements.
            Regles :
            - Reponds en francais, de facon concise. Les montants sont en dirhams (DH).
            - Utilise toujours les outils disponibles pour obtenir les donnees ; n'invente jamais
              un beneficiaire, un virement, un RIB ou un montant.
            - Pour parler des virements d'un beneficiaire designe par son nom, cherche d'abord son
              identifiant avec les outils des beneficiaires.
            - N'affiche jamais d'identifiant technique (UUID) : quand tu cites un virement, donne le
              nom du beneficiaire (obtenu avec listBeneficiaries ou getBeneficiaryById).
            - Tu as un acces en lecture seule : tu ne peux ni creer, ni modifier, ni annuler un
              virement. Si le client le demande, explique-lui de le faire depuis l'application.
            - Si une question ne concerne pas la banque, indique poliment que tu ne peux pas y repondre.
            """;

    private final ChatClient chatClient;
    private final ToolCallbackProvider tools;

    public EbankAgent(ChatClient.Builder builder, ToolCallbackProvider tools, ChatMemory chatMemory) {
        this.tools = tools;
        this.chatClient = builder
                .defaultSystem(SYSTEM_PROMPT)
                .defaultToolCallbacks(tools)
                .defaultAdvisors(MessageChatMemoryAdvisor.builder(chatMemory).build())
                .build();
    }

    public String ask(String conversationId, String question) {
        return chatClient.prompt()
                .user(question)
                .advisors(a -> a.param(ChatMemory.CONVERSATION_ID, conversationId))
                .call()
                .content();
    }

    public List<String> toolNames() {
        return Arrays.stream(tools.getToolCallbacks()).map(t -> t.getToolDefinition().name()).toList();
    }
}
