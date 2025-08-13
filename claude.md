# Fantasy Football ELO Dashboard - Claude Context

## Project Overview
A modern fantasy football analytics platform that calculates and tracks ELO ratings for NFL players using real ESPN data. Features a React/Next.js frontend with glass morphism design and a Spring Boot backend with H2 database.

## Quick Start Commands

### Development Startup
```bash
# Start Backend (H2 database, dev profile)
cd backend && ./gradlew bootRun --args='--spring.profiles.active=dev'

# Start Frontend (separate terminal)
cd frontend && npm run dev
```

### Health Checks
```bash
# Check backend health
curl http://localhost:8080/api/actuator/health

# Check player count
curl http://localhost:8080/api/players?size=1 | grep totalElements
```

### Load More ESPN Data
```bash
# Load additional players (if needed)
curl -X POST "http://localhost:8080/api/dev/ingest/players?limit=100&offset=0"
```

## Project Structure

### Backend (Spring Boot)
- **Port**: 8080
- **Database**: H2 in-memory (dev profile)
- **Main API**: `/api/players`, `/api/teams`
- **Dev Endpoints**: `/api/dev/*` (ESPN data ingestion)
- **Health**: `/api/actuator/health`

### Frontend (Next.js)
- **Port**: 3000
- **Framework**: React 18 + TypeScript
- **Styling**: Tailwind CSS with custom glass morphism theme
- **UI**: Radix UI components + custom components

## Key Features Implemented

###  Modern UI/UX
- Glass morphism design with dark theme
- Custom color palette: Electric blue (#3B82F6), Emerald (#10B981), Purple (#8B5CF6)
- Responsive table layout replacing card grid
- Interactive player analytics modal

###  Data Management
- Real ESPN API integration
- 48+ players loaded with good position distribution:
  - 4 QBs, 14 RBs, 9 TEs, 21 WRs
- ELO calculation and tracking
- CORS configuration for frontend-backend communication

###  Analytics Features
- Player table with sortable columns
- Detailed analytics modal with 4 tabs:
  - Performance history
  - Upcoming matchups
  - ELO calculation factors
  - Season projections
- Position-based filtering and sorting

## Common Issues & Solutions

### CORS Issues
- Fixed with global CorsConfig.java
- Actuator endpoints have specific CORS configuration

### ESPN Data Loading
- Use dev endpoints: `/api/dev/ingest/players`
- Can fail if called too rapidly (wait between calls)
- Check backend logs for ingestion status

## Development Workflow

### Testing Changes
```bash
# Backend: Check logs for errors
# Frontend: Monitor at http://localhost:3000
# API: Use curl or browser dev tools
```

### Adding New Features
1. Update types in `/frontend/src/types/player.ts`
2. Modify backend entities if needed
3. Update UI components consistently
4. Test table functionality and modal interactions

## Key Files

### Frontend
- `src/components/PlayerTable.tsx` - Main table component
- `src/components/PlayerAnalyticsModal.tsx` - Detailed player analytics
- `src/components/PlayerDashboard.tsx` - Main dashboard container
- `src/types/player.ts` - TypeScript type definitions
- `tailwind.config.ts` - Custom theme configuration

### Backend
- `src/main/java/com/ffelo/api/controller/DevController.java` - ESPN data ingestion
- `src/main/java/com/ffelo/api/config/CorsConfig.java` - CORS configuration
- `src/main/resources/application-dev.yml` - Development configuration

## Performance Notes
- H2 database resets on restart (use dev profile)
- ESPN API has rate limits (space out data loading calls)
- Frontend optimized for 50+ players per page
- Modal components use React portals for performance

## Current Player Data Status
- **Position Distribution**: Well-balanced across all skill positions

## Lint & Type Check Commands
```bash
# Frontend
cd frontend && npm run lint
cd frontend && npm run typecheck

# Backend
cd backend && ./gradlew check
```

## Next Steps Suggestions
- setup docker container for dev db 
- Implement real matchup difficulty calculations
- Add player comparison features