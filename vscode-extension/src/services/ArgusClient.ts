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

	private readonly baseUrl: string;
	private readonly timeoutMs: number;

	constructor(baseUrl: string, timeoutMs: number = 5000) {
		this.baseUrl = baseUrl;
		this.timeoutMs = timeoutMs;
	}

    async checkHealth(): Promise<HealthResponse> {
        const signal = AbortSignal.timeout(this.timeoutMs);

        try {
            const response = await fetch(
                `${this.baseUrl}/actuator/health`,
                { signal }
            );

            if (!response.ok) {
                throw new ArgusClientError(
                    'HTTP',
                    `HTTP error: ${response.status}`,
                    response.status
                );
            }

            const data: HealthResponse = await response.json() as HealthResponse;

            return data;

        } catch (error) {
            if (error instanceof ArgusClientError) {
                throw error;
            }

            if (signal.aborted) {
                throw new ArgusClientError(
                    'TIMEOUT',
                    'Health request timed out'
                );
            }

            if (error instanceof TypeError) {
                throw new ArgusClientError(
                    'CONNECTION',
                    'Could not connect to ARGUS backend'
                );
            }

            throw error;
        }
    }

}