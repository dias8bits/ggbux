import { InjectionToken } from '@angular/core';

export interface RuntimeConfig {
  apiUrl: string;
}

export const RUNTIME_CONFIG = new InjectionToken<RuntimeConfig>('RUNTIME_CONFIG');

export async function loadRuntimeConfig(url: string | null): Promise<RuntimeConfig> {
  if (!url) {
    return { apiUrl: '' };
  }
  try {
    const response = await fetch(url, { cache: 'no-store' });
    if (!response.ok) {
      throw new Error(`HTTP ${response.status}`);
    }
    const config = await response.json();
    return { apiUrl: String(config.apiUrl ?? '').replace(/\/+$/, '') };
  } catch (error) {
    console.error('Falha ao carregar a configuração', error);
    return { apiUrl: '' };
  }
}
