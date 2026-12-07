export type PersonType = 'PHYSICAL' | 'MORAL';

export interface Beneficiary {
  id: string;
  firstName: string | null;
  lastName: string;
  rib: string;
  type: PersonType;
}

export interface BeneficiaryRequest {
  firstName: string | null;
  lastName: string;
  rib: string;
  type: PersonType;
}
