import { PlayerDashboard } from '@/components/PlayerDashboard'
import { AnalyticsDashboard } from '@/components/AnalyticsDashboard'
import { Tabs, TabsContent, TabsList, TabsTrigger } from '@/components/ui/tabs'
import { Trophy, BarChart3 } from 'lucide-react'

export default function Home() {
  return (
    <main className="container mx-auto px-4 py-8 lg:px-8">
      <div className="flex flex-col space-y-8 animate-fade-in">
        {/* Hero Header */}
        <div className="relative overflow-hidden rounded-2xl glass p-8 lg:p-12">
          <div className="absolute inset-0 bg-gradient-to-br from-ff-blue/20 via-transparent to-ff-purple/20"></div>
          <div className="relative z-10">
            <div className="flex items-center gap-3 mb-4">
              <Trophy className="h-8 w-8 text-ff-blue animate-glow" />
              <h1 className="text-4xl lg:text-6xl font-bold gradient-text-blue">
                Fantasy Football
              </h1>
            </div>
            <h2 className="text-2xl lg:text-3xl font-semibold text-ff-text-secondary mb-6">
              ELO Rating Dashboard
            </h2>
            <p className="text-lg text-ff-text-secondary max-w-2xl leading-relaxed">
              Advanced analytics and ELO ratings for fantasy football players. 
              Make data-driven decisions with real-time ESPN data and sophisticated algorithms.
            </p>
            
            {/* Stats Grid */}
            <div className="grid grid-cols-2 lg:grid-cols-4 gap-4 mt-8">
              <div className="glass rounded-xl p-4 text-center">
                <div className="text-2xl font-bold gradient-text-emerald">2024</div>
                <div className="text-sm text-ff-text-secondary">Season</div>
              </div>
              <div className="glass rounded-xl p-4 text-center">
                <div className="text-2xl font-bold gradient-text-blue">Live</div>
                <div className="text-sm text-ff-text-secondary">Data</div>
              </div>
              <div className="glass rounded-xl p-4 text-center">
                <div className="text-2xl font-bold text-ff-amber">ELO</div>
                <div className="text-sm text-ff-text-secondary">Ratings</div>
              </div>
              <div className="glass rounded-xl p-4 text-center">
                <div className="text-2xl font-bold text-ff-purple">AI</div>
                <div className="text-sm text-ff-text-secondary">Powered</div>
              </div>
            </div>
          </div>
        </div>

        {/* Navigation Tabs */}
        <Tabs defaultValue="players" className="space-y-6">
          <TabsList className="glass grid w-full grid-cols-2 p-2 h-14 rounded-2xl">
            <TabsTrigger 
              value="players" 
              className="flex items-center gap-2 text-base font-medium rounded-xl transition-all duration-300 data-[state=active]:bg-ff-blue data-[state=active]:text-white data-[state=active]:shadow-lg"
            >
              <Trophy className="h-5 w-5" />
              Player Dashboard
            </TabsTrigger>
            <TabsTrigger 
              value="analytics"
              className="flex items-center gap-2 text-base font-medium rounded-xl transition-all duration-300 data-[state=active]:bg-ff-purple data-[state=active]:text-white data-[state=active]:shadow-lg"
            >
              <BarChart3 className="h-5 w-5" />
              Analytics
            </TabsTrigger>
          </TabsList>
          
          <TabsContent value="players" className="space-y-6">
            <PlayerDashboard />
          </TabsContent>
          
          <TabsContent value="analytics" className="space-y-6">
            <AnalyticsDashboard />
          </TabsContent>
        </Tabs>
      </div>
    </main>
  )
}