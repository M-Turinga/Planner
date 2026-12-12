import type { UserConfigFn } from 'vite';
import { overrideVaadinConfig } from './vite.generated';

const customConfig = ((_env: any) => ({})) as UserConfigFn;

export default overrideVaadinConfig(customConfig);
