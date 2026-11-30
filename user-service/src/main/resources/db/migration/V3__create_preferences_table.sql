-- Tabela de Preferências (Especificação 4.3)
CREATE TABLE preferences (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID REFERENCES users(id) ON DELETE CASCADE,
    favorite_specialty VARCHAR(50),
    search_radius_meters INT DEFAULT 5000,
    created_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP
);

-- Cada usuário possui um único registro de preferências.
CREATE UNIQUE INDEX ux_preferences_user_id ON preferences (user_id);
