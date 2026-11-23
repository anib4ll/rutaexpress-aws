export const APPLICATION_ROLES = {
  admin: 'Shipment.Admin',
  operator: 'Shipment.Operator',
  courier: 'Shipment.Courier'
} as const;

export type ApplicationRole = typeof APPLICATION_ROLES[keyof typeof APPLICATION_ROLES];
