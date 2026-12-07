import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';

export interface ChatResponse {
  conversationId: string;
  answer: string;
}

@Injectable({ providedIn: 'root' })
export class ChatService {
  private http = inject(HttpClient);

  ask(conversationId: string, message: string): Observable<ChatResponse> {
    return this.http.post<ChatResponse>(`${environment.gatewayUrl}/chat`, { conversationId, message });
  }
}
