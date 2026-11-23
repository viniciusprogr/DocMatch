-- Tabela de Histórico de Recomendações (Especificação 4.3)
CREATE TABLE recommendation_history (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID REFERENCES users(id) ON DELETE SET NULL,
    request_type VARCHAR(20) NOT NULL,
    raw_query TEXT NOT NULL,
    latitude DECIMAL(10, 8) NOT NULL,
    longitude DECIMAL(11, 8) NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

-- Consulta do histórico do usuário, mais recente primeiro.
CREATE INDEX ix_recommendation_history_user_created ON recommendation_history (user_id, created_at DESC);
