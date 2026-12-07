import { HttpClient } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import { Beneficiary, BeneficiaryRequest } from '../models/beneficiary.model';

@Injectable({ providedIn: 'root' })
export class BeneficiaryService {
  private http = inject(HttpClient);
  private url = environment.gatewayUrl;

  // Lecture : cote query (projection)
  getAll(): Observable<Beneficiary[]> {
    return this.http.get<Beneficiary[]>(`${this.url}/query/beneficiaries`);
  }

  search(keyword: string): Observable<Beneficiary[]> {
    return this.http.get<Beneficiary[]>(`${this.url}/query/beneficiaries/search`, { params: { keyword } });
  }

  // Ecriture : cote command (l'API renvoie l'identifiant de l'agregat)
  create(request: BeneficiaryRequest): Observable<string> {
    return this.http.post(`${this.url}/commands/beneficiaries`, request, { responseType: 'text' });
  }

  update(id: string, request: BeneficiaryRequest): Observable<string> {
    return this.http.put(`${this.url}/commands/beneficiaries/${id}`, request, { responseType: 'text' });
  }

  delete(id: string): Observable<string> {
    return this.http.delete(`${this.url}/commands/beneficiaries/${id}`, { responseType: 'text' });
  }
}
