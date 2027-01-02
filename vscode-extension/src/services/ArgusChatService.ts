import type { ArgusClient } from './ArgusClient';
import type { ChatAnswer } from '../types/chat';

export class ArgusChatService {
    private readonly client: ArgusClient;

    private indexingPromise?: Promise<void>;

    constructor(client: ArgusClient) {
        this.client = client;
    }

    async prepareProject(projectRoot: string): Promise<void> {

        if (this.indexingPromise) {
            return this.indexingPromise;
        }

        this.indexingPromise = this.client.indexProject(projectRoot);

        try {
            await this.indexingPromise;
        } finally {
            this.indexingPromise = undefined;
        }
    }

    async answer( projectRoot: string, question: string ): Promise<ChatAnswer> {

        if (this.indexingPromise) {
            try {
                await this.indexingPromise;
            } catch (error) {
                console.error('Error en la indexación inicial:', error);
            }
        }

        return this.client.answer(projectRoot, question);
    }
}