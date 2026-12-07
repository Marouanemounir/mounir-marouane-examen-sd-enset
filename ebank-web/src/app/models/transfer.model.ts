export type TransferType = 'NORMAL' | 'INSTANT';
export type TransferStatus = 'PENDING' | 'EXECUTED' | 'REJECTED' | 'CANCELED';

export interface Transfer {
  id: string;
  beneficiaryId: string;
  sourceRib: string;
  amount: number;
  description: string;
  date: string;
  type: TransferType;
  status: TransferStatus;
  statusReason: string | null;
}

export interface TransferRequest {
  beneficiaryId: string;
  sourceRib: string;
  amount: number;
  description: string;
  type: TransferType;
}
