import { describe, expect, it } from 'vitest';
import { maskStudentNo, passwordValidationMessage } from './validation';

describe('validation utilities', () => {
  it('validates password length and character composition', () => {
    expect(passwordValidationMessage('12345678')).not.toBeNull();
    expect(passwordValidationMessage('abcdefgh')).not.toBeNull();
    expect(passwordValidationMessage('short1')).not.toBeNull();
    expect(passwordValidationMessage('Campus2026')).toBeNull();
  });

  it('masks student number for display', () => {
    expect(maskStudentNo('209901234567')).toBe('2099****67');
    expect(maskStudentNo('12345')).toBe('******');
  });
});
