import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import { Transfer, TransferRequest, TransferStatus } from '../models/transfer.model';

@Injectable({ providedIn: 'root' })
export class TransferService {
  private http = inject(HttpClient);
  private url = environment.gatewayUrl;

  getAll(status?: TransferStatus | ''): Observable<Transfer[]> {
    const params: Record<string, string> = status ? { status } : {};
    return this.http.get<Transfer[]>(`${this.url}/query/transfers`, { params });
  }

  create(request: TransferRequest): Observable<string> {
    return this.http.post(`${this.url}/commands/transfers`, request, { responseType: 'text' });
  }

  execute(id: string): Observable<string> {
    return this.http.put(`${this.url}/commands/transfers/${id}/execute`, {}, { responseType: 'text' });
  }

  reject(id: string, reason: string): Observable<string> {
    return this.http.put(`${this.url}/commands/transfers/${id}/reject`, { reason }, { responseType: 'text' });
  }

  cancel(id: string, reason?: string): Observable<string> {
    return this.http.put(`${this.url}/commands/transfers/${id}/cancel`, { reason }, { responseType: 'text' });
  }
}
