import axios, { type AxiosInstance } from 'axios';

import type {
    AnswerRequest,
    ChatAnswer,
    CodeReference,
    IndexRequest
} from '../types/chat';

interface HealthResponse {
    status: string;
}

export type ArgusErrorType =
    | 'CONNECTION'
    | 'TIMEOUT'
    | 'HTTP'
    | 'INVALID_RESPONSE';

export class ArgusClientError extends Error {

    public readonly type: ArgusErrorType;
    public readonly statusCode?: number;

    constructor(
        type: ArgusErrorType,
        message: string,
        statusCode?: number
    ) {
        super(message);

        this.type = type;
        this.statusCode = statusCode;
        this.name = 'ArgusClientError';
    }
}

export class ArgusClient {

    private readonly client: AxiosInstance;

    private static readonly INDEX_TIMEOUT = 600_000;

    private static readonly ANSWER_TIMEOUT = 300_000;

    constructor(baseUrl: string, timeoutMs: number = 5000) {

        this.client = axios.create({
            baseURL: baseUrl,
            timeout: timeoutMs,
            adapter: 'http',
            proxy: false
        });
    }

    async checkHealth(): Promise<HealthResponse> {

        try {
            const response = await this.client.get<HealthResponse>('/actuator/health');

            return response.data;
        } catch (error) {
            this.handleError(error);
        }
    }

    async indexProject(projectRoot: string): Promise<void> {

        const request: IndexRequest = {
            projectRoot
        };

        try {
            await this.client.post(
                '/api/index',
                request,
                {
                    timeout: ArgusClient.INDEX_TIMEOUT
                }
            );

        } catch (error) {
            this.handleError(error);
        }
    }

    async answer(
        projectRoot: string,
        question: string,
        k: number = 5
    ): Promise<ChatAnswer> {

        const request: AnswerRequest = {
            projectRoot,
            question,
            k
        };

        try {
            const response = await this.client.post<unknown>(
                '/api/answer',
                request,
                {
                    timeout: ArgusClient.ANSWER_TIMEOUT
                }
            );

            return this.parseAnswer(response.data);

        } catch (error) {
            this.handleError(error);
        }
    }

    private parseAnswer(data: unknown): ChatAnswer {

        if (
            typeof data !== 'object' ||
            data === null ||
            !('answer' in data) ||
            typeof data.answer !== 'string' ||
            !('sufficientEvidence' in data) ||
            typeof data.sufficientEvidence !== 'boolean' ||
            !('references' in data) ||
            !Array.isArray(data.references)
        ) {
            throw new ArgusClientError(
                'INVALID_RESPONSE',
                'Respuesta inválida del backend de ARGUS.'
            );
        }

        const references: CodeReference[] = data.references.map(
            (reference: unknown) => {

                if (
                    typeof reference !== 'object' ||
                    reference === null ||
                    !('referenceHitId' in reference) ||
                    typeof reference.referenceHitId !== 'string' ||
                    !('relativePath' in reference) ||
                    typeof reference.relativePath !== 'string' ||
                    !('startLine' in reference) ||
                    !this.isLine(reference.startLine) ||
                    !('endLine' in reference) ||
                    !this.isLine(reference.endLine)
                ) {
                    throw new ArgusClientError(
                        'INVALID_RESPONSE',
                        'Referencia de código inválida.'
                    );
                }

                return {
                    referenceHitId: reference.referenceHitId,
                    relativePath: reference.relativePath,
                    startLine: reference.startLine,
                    endLine: reference.endLine
                };
            }
        );

        return {
            answer: data.answer,
            sufficientEvidence: data.sufficientEvidence,
            references
        };
    }

    private isLine(value: unknown): value is number | null {
        return value === null ||
            (
                typeof value === 'number' &&
                Number.isInteger(value) &&
                value >= 0
            );
    }

    private handleError(error: unknown): never {

        if (!axios.isAxiosError(error)) {
            throw error;
        }

        if (
            error.code === 'ECONNABORTED' ||
            error.code === 'ETIMEDOUT'
        ) {
            throw new ArgusClientError(
                'TIMEOUT',
                'Se ha agotado el tiempo de espera.'
            );
        }

        if (error.response) {
            throw new ArgusClientError(
                'HTTP',
                `HTTP error: ${error.response.status}`,
                error.response.status
            );
        }

        throw new ArgusClientError(
            'CONNECTION',
            'No se ha podido conectar con ARGUS.'
        );
    }
}