import axios, { type AxiosInstance } from 'axios';
interface HealthResponse {
    status: string;
}

export type ArgusErrorType =
    | 'CONNECTION'
    | 'TIMEOUT'
    | 'HTTP';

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

            if (!axios.isAxiosError(error)) {
                throw error;
            }

            if (error.code === 'ECONNABORTED' || error.code === 'ETIMEDOUT') {
                throw new ArgusClientError(
                    'TIMEOUT',
                    'Health request timed out'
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
                'Could not connect to ARGUS backend'
            );
        }
    }

}