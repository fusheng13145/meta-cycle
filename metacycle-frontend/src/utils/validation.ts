export function passwordValidationMessage(password: string): string | null {
  if (password.length < 8 || password.length > 64) {
    return '密码长度须为 8-64 位';
  }
  if (!/[A-Za-z]/.test(password) || !/\d/.test(password)) {
    return '密码须同时包含字母和数字';
  }
  return null;
}

export function maskStudentNo(studentNo: string): string {
  if (studentNo.length < 8) return '******';
  return `${studentNo.slice(0, 4)}****${studentNo.slice(-2)}`;
}
