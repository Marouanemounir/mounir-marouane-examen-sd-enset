import { HttpErrorResponse } from '@angular/common/http';
import { Component, inject, OnInit, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Beneficiary, BeneficiaryRequest } from '../../models/beneficiary.model';
import { BeneficiaryService } from '../../services/beneficiary.service';
import { errorMessage } from '../../services/http-error';

@Component({
  selector: 'app-beneficiaries',
  imports: [FormsModule],
  templateUrl: './beneficiaries.html',
})
export class Beneficiaries implements OnInit {
  private service = inject(BeneficiaryService);

  beneficiaries = signal<Beneficiary[]>([]);
  error = signal<string | null>(null);
  success = signal<string | null>(null);
  editingId = signal<string | null>(null);
  keyword = '';
  form: BeneficiaryRequest = this.emptyForm();

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    const source = this.keyword ? this.service.search(this.keyword) : this.service.getAll();
    source.subscribe({
      next: data => this.beneficiaries.set(data),
      error: (err: HttpErrorResponse) => this.error.set(errorMessage(err)),
    });
  }

  save(): void {
    this.error.set(null);
    const id = this.editingId();
    const request = { ...this.form, firstName: this.form.type === 'MORAL' ? null : this.form.firstName };
    const call = id ? this.service.update(id, request) : this.service.create(request);
    call.subscribe({
      next: () => {
        this.success.set(id ? 'Beneficiaire modifie' : 'Beneficiaire cree');
        this.reset();
        this.refreshSoon();
      },
      error: (err: HttpErrorResponse) => this.error.set(errorMessage(err)),
    });
  }

  edit(b: Beneficiary): void {
    this.editingId.set(b.id);
    this.form = { firstName: b.firstName, lastName: b.lastName, rib: b.rib, type: b.type };
  }

  remove(b: Beneficiary): void {
    if (!confirm(`Supprimer le beneficiaire ${b.lastName} ?`)) return;
    this.service.delete(b.id).subscribe({
      next: () => { this.success.set('Beneficiaire supprime'); this.refreshSoon(); },
      error: (err: HttpErrorResponse) => this.error.set(errorMessage(err)),
    });
  }

  reset(): void {
    this.editingId.set(null);
    this.form = this.emptyForm();
  }

  // La projection est mise a jour de facon asynchrone (coherence a terme) : on relit un peu apres
  private refreshSoon(): void {
    setTimeout(() => this.load(), 400);
  }

  private emptyForm(): BeneficiaryRequest {
    return { firstName: '', lastName: '', rib: '', type: 'PHYSICAL' };
  }
}
