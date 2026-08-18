import { Navigate, Route, Routes } from 'react-router-dom'
import { Inicio } from './pages/Inicio'
import { Recepcao } from './pages/Recepcao'
import { Guiche } from './pages/Guiche'
import { Painel } from './pages/Painel'
import { Historico } from './pages/Historico'

export function App() {
  return (
    <Routes>
      <Route path="/" element={<Inicio />} />
      <Route path="/recepcao" element={<Recepcao />} />
      <Route path="/guiche" element={<Guiche />} />
      <Route path="/painel" element={<Painel />} />
      <Route path="/historico" element={<Historico />} />
      <Route path="*" element={<Navigate to="/" replace />} />
    </Routes>
  )
}
