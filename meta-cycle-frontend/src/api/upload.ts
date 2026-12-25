import { request } from './http';

export async function uploadImage(file: File): Promise<string> {
  const formData = new FormData();
  formData.append('file', file);
  const result = await request<{ url: string }>({
    method: 'POST',
    url: '/v1/uploads/images',
    data: formData,
    timeout: 30000,
  });
  return result.url;
}
