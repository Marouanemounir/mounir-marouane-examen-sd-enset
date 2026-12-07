import { DatePipe, DecimalPipe } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, computed, inject, OnInit, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Beneficiary } from '../../models/beneficiary.model';
import { Transfer, TransferRequest, TransferStatus } from '../../models/transfer.model';
import { BeneficiaryService } from '../../services/beneficiary.service';
import { errorMessage } from '../../services/http-error';
import { TransferService } from '../../services/transfer.service';

@Component({
  selector: 'app-transfers',
  imports: [FormsModule, DatePipe, DecimalPipe],
  templateUrl: './transfers.html',
})
export class Transfers implements OnInit {
  private transferService = inject(TransferService);
  private beneficiaryService = inject(BeneficiaryService);

  transfers = signal<Transfer[]>([]);
  beneficiaries = signal<Beneficiary[]>([]);
  beneficiaryNames = computed(() =>
    new Map(this.beneficiaries().map(b => [b.id, `${b.firstName ?? ''} ${b.lastName}`.trim()])));
  error = signal<string | null>(null);
  success = signal<string | null>(null);
  statusFilter: TransferStatus | '' = '';
  readonly statuses: TransferStatus[] = ['PENDING', 'EXECUTED', 'REJECTED', 'CANCELED'];
  form: TransferRequest = this.emptyForm();

  ngOnInit(): void {
    this.beneficiaryService.getAll().subscribe(data => this.beneficiaries.set(data));
    this.load();
  }

  load(): void {
    this.transferService.getAll(this.statusFilter).subscribe({
      next: data => this.transfers.set(data),
      error: (err: HttpErrorResponse) => this.error.set(errorMessage(err)),
    });
  }

  create(): void {
    this.error.set(null);
    this.transferService.create(this.form).subscribe({
      next: () => { this.success.set('Virement cree (en attente)'); this.form = this.emptyForm(); this.refreshSoon(); },
      error: (err: HttpErrorResponse) => this.error.set(errorMessage(err)),
    });
  }

  execute(t: Transfer): void {
    this.run(this.transferService.execute(t.id), 'Virement execute');
  }

  reject(t: Transfer): void {
    const reason = prompt('Motif du rejet :');
    if (reason === null) return;
    this.run(this.transferService.reject(t.id, reason), 'Virement rejete');
  }

  cancel(t: Transfer): void {
    if (!confirm('Annuler ce virement ?')) return;
    this.run(this.transferService.cancel(t.id, 'Annule par le client'), 'Virement annule');
  }

  badge(status: TransferStatus): string {
    return { PENDING: 'text-bg-warning', EXECUTED: 'text-bg-success', REJECTED: 'text-bg-danger', CANCELED: 'text-bg-secondary' }[status];
  }

  private run(call: ReturnType<TransferService['execute']>, message: string): void {
    this.error.set(null);
    call.subscribe({
      next: () => { this.success.set(message); this.refreshSoon(); },
      error: (err: HttpErrorResponse) => this.error.set(errorMessage(err)),
    });
  }

  private refreshSoon(): void {
    setTimeout(() => this.load(), 400);
  }

  private emptyForm(): TransferRequest {
    return { beneficiaryId: '', sourceRib: '', amount: 0, description: '', type: 'NORMAL' };
  }
}
