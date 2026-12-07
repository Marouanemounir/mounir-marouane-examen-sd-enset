import { HttpErrorResponse } from '@angular/common/http';
import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ChatService } from '../../services/chat.service';
import { errorMessage } from '../../services/http-error';

interface ChatMessage {
  role: 'user' | 'assistant';
  text: string;
}

@Component({
  selector: 'app-chat',
  imports: [FormsModule],
  templateUrl: './chat.html',
  styles: [`.bubble { white-space: pre-wrap; max-width: 75%; }`],
})
export class Chat {
  private chatService = inject(ChatService);
  private conversationId = crypto.randomUUID();

  messages = signal<ChatMessage[]>([
    { role: 'assistant', text: 'Bonjour ! Je peux vous renseigner sur vos beneficiaires et vos virements.' },
  ]);
  loading = signal(false);
  question = '';
  readonly suggestions = [
    'Quels sont mes beneficiaires ?',
    'Quels virements sont en attente ?',
    'Pourquoi mon dernier virement a-t-il ete rejete ?',
  ];

  send(text = this.question): void {
    const message = text.trim();
    if (!message || this.loading()) return;
    this.messages.update(m => [...m, { role: 'user', text: message }]);
    this.question = '';
    this.loading.set(true);
    this.chatService.ask(this.conversationId, message).subscribe({
      next: res => this.reply(res.answer),
      error: (err: HttpErrorResponse) => this.reply(`Erreur : ${errorMessage(err)}`),
    });
  }

  private reply(text: string): void {
    // Le modele renvoie du Markdown simple : on retire les ** pour un affichage texte propre
    this.messages.update(m => [...m, { role: 'assistant', text: text.replace(/\*\*/g, '') }]);
    this.loading.set(false);
  }
}
