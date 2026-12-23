import { describe, expect, it } from 'vitest';
import { formatMoney, validateListingDraft } from './item';

describe('listing validation and money formatting', () => {
  it('validates buy/rent combinations', () => {
    expect(validateListingDraft({ title: '教材', saleEnabled: false, rentEnabled: false })).not.toBeNull();
    expect(validateListingDraft({ title: '教材', saleEnabled: true, salePrice: 0, rentEnabled: false })).not.toBeNull();
    expect(validateListingDraft({ title: '教材', saleEnabled: false, rentEnabled: true, dailyRent: 5, depositAmount: 0 })).toBeNull();
    expect(validateListingDraft({ title: '教材', saleEnabled: true, salePrice: 20, rentEnabled: true, dailyRent: 3, depositAmount: 30 })).toBeNull();
  });

  it('formats decimal prices safely', () => {
    expect(formatMoney(8.5)).toBe('8.50');
    expect(formatMoney(null)).toBe('0.00');
  });
});
