-- Teams table
CREATE TABLE teams (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    abbreviation VARCHAR(5) NOT NULL UNIQUE,
    city VARCHAR(100) NOT NULL,
    primary_color VARCHAR(7),
    secondary_color VARCHAR(7),
    logo_url VARCHAR(255),
    created_at TIMESTAMP DEFAULT NOW() NOT NULL,
    updated_at TIMESTAMP DEFAULT NOW() NOT NULL
);

-- Players table
CREATE TABLE players (
    id BIGSERIAL PRIMARY KEY,
    espn_id VARCHAR(50) UNIQUE,
    name VARCHAR(100) NOT NULL,
    position VARCHAR(5) NOT NULL,
    team_id BIGINT REFERENCES teams(id),
    jersey_number INTEGER,
    height_inches INTEGER,
    weight_lbs INTEGER,
    experience INTEGER,
    current_elo_rating DECIMAL(8,2) DEFAULT 1500.0,
    peak_elo_rating DECIMAL(8,2),
    created_at TIMESTAMP DEFAULT NOW() NOT NULL,
    updated_at TIMESTAMP DEFAULT NOW() NOT NULL
);

-- Player ELO History table
CREATE TABLE player_elo_history (
    id BIGSERIAL PRIMARY KEY,
    player_id BIGINT REFERENCES players(id) NOT NULL,
    week INTEGER NOT NULL,
    season INTEGER NOT NULL,
    elo_rating DECIMAL(8,2) NOT NULL,
    performance_score DECIMAL(5,3),
    opponent_team_id BIGINT REFERENCES teams(id),
    game_date DATE,
    created_at TIMESTAMP DEFAULT NOW() NOT NULL
);

-- Game Statistics table
CREATE TABLE game_statistics (
    id BIGSERIAL PRIMARY KEY,
    player_id BIGINT REFERENCES players(id) NOT NULL,
    game_id VARCHAR(50),
    week INTEGER,
    season INTEGER,
    
    -- Universal stats
    snaps_played INTEGER DEFAULT 0,
    fantasy_points DECIMAL(5,2) DEFAULT 0,
    
    -- QB Stats
    passing_attempts INTEGER DEFAULT 0,
    passing_completions INTEGER DEFAULT 0,
    passing_yards INTEGER DEFAULT 0,
    passing_touchdowns INTEGER DEFAULT 0,
    interceptions INTEGER DEFAULT 0,
    passer_rating DECIMAL(5,2),
    air_yards INTEGER DEFAULT 0,
    
    -- Rushing Stats (QB, RB, WR, TE)
    rushing_attempts INTEGER DEFAULT 0,
    rushing_yards INTEGER DEFAULT 0,
    rushing_touchdowns INTEGER DEFAULT 0,
    goal_line_carries INTEGER DEFAULT 0,
    
    -- Receiving Stats (WR, TE, RB)
    targets INTEGER DEFAULT 0,
    receptions INTEGER DEFAULT 0,
    receiving_yards INTEGER DEFAULT 0,
    receiving_touchdowns INTEGER DEFAULT 0,
    yards_after_catch INTEGER DEFAULT 0,
    red_zone_targets INTEGER DEFAULT 0,
    
    created_at TIMESTAMP DEFAULT NOW() NOT NULL
);

-- Team Defense Ratings table
CREATE TABLE team_defense_ratings (
    id BIGSERIAL PRIMARY KEY,
    team_id BIGINT REFERENCES teams(id) NOT NULL,
    season INTEGER NOT NULL,
    week INTEGER NOT NULL,
    vs_qb_rating DECIMAL(8,2) DEFAULT 1500.0,
    vs_rb_rating DECIMAL(8,2) DEFAULT 1500.0,
    vs_wr_rating DECIMAL(8,2) DEFAULT 1500.0,
    vs_te_rating DECIMAL(8,2) DEFAULT 1500.0,
    updated_at TIMESTAMP DEFAULT NOW() NOT NULL
);

-- Create indexes for performance
CREATE INDEX idx_players_position ON players(position);
CREATE INDEX idx_players_team_id ON players(team_id);
CREATE INDEX idx_players_espn_id ON players(espn_id);
CREATE INDEX idx_player_elo_history_player_id ON player_elo_history(player_id);
CREATE INDEX idx_player_elo_history_season_week ON player_elo_history(season, week);
CREATE INDEX idx_game_statistics_player_id ON game_statistics(player_id);
CREATE INDEX idx_game_statistics_season_week ON game_statistics(season, week);
CREATE INDEX idx_team_defense_ratings_team_season ON team_defense_ratings(team_id, season, week);