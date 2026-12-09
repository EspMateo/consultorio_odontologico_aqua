import './App.css'
import Login from './Components/Login/Login';
import Register from './Components/Register/Register';
import Dashboard from './Components/Dashboard/Dashboard';
import ProtectedRoute from './Components/ProtectedRoute/ProtectedRoute';
import Perfil from './Components/Perfil/Perfil';
import EditarPaciente from './Components/EditarPaciente';
import HistoriaClinica from './Components/HistoriaClinica';
import TablaPacientes from './Components/TablaPacientes';
import PatientRegistration from './Components/PatientRegistration';
import Odontograma from './Components/Odontograma/Odontograma';
import Periodoncia from './Components/Periodoncia/Periodoncia';
import Periodontograma from './Components/Periodontograma/Periodontograma';
import Presupuesto from './Components/Presupuesto/Presupuesto';
import Endodoncia from './Components/Endodoncia/Endodoncia';
import Ortodoncia from './Components/Ortodoncia/Ortodoncia';
import ControlFinanciero from './Components/ControlFinanciero/ControlFinanciero';
import AdminLayout from './Components/Admin/AdminLayout';
import AdminUsuarios from './Components/Admin/AdminUsuarios';
import AdminSupervision from './Components/Admin/AdminSupervision';
import CambiarPassword from './Components/CambiarPassword/CambiarPassword';
import RecuperarPassword from './Components/RecuperarPassword/RecuperarPassword';
import HorariosAtencion from './Components/Horarios/HorariosAtencion';
import React from 'react';
import { HashRouter as Router, Routes, Route, Navigate } from 'react-router-dom';


function App() {
  return (
    <Router>
      <Routes>
        <Route path="/" element={<Login />} />
        <Route path="/register" element={<Register />} />
        <Route path="/recuperar-password" element={<RecuperarPassword />} />
        <Route
          path="/cambiar-password"
          element={
            <ProtectedRoute permitirCambioPassword>
              <CambiarPassword />
            </ProtectedRoute>
          }
        />
        {/* Administrador de la aplicación: solo ADMIN */}
        <Route
          path="/admin"
          element={
            <ProtectedRoute roles={['ADMIN']}>
              <AdminLayout />
            </ProtectedRoute>
          }
        >
          <Route index element={<Navigate to="usuarios" replace />} />
          <Route path="usuarios" element={<AdminUsuarios />} />
          <Route path="supervision" element={<AdminSupervision />} />
          <Route path="perfil" element={<Perfil />} />
        </Route>
        {/* Consultorio: solo usuarios normales */}
        <Route 
          path="/dashboard" 
          element={
            <ProtectedRoute roles={['USER']}>
              <Dashboard />
            </ProtectedRoute>
          }
        >
          <Route index element={<PatientRegistration />} />
          <Route path="pacientes" element={<TablaPacientes />} />
          <Route path="pacientes/editar/:id" element={<EditarPaciente />} />
          <Route path="pacientes/historia-clinica/:id" element={<HistoriaClinica />} />
          <Route path="pacientes/odontograma/:id" element={<Odontograma />} />
          <Route path="pacientes/periodontograma/:id" element={<Periodontograma />} />
          <Route path="pacientes/periodoncia/:id" element={<Periodoncia />} />
          <Route path="pacientes/presupuesto/:id" element={<Presupuesto />} />
          <Route path="pacientes/endodoncia/:id" element={<Endodoncia />} />
          <Route path="pacientes/ortodoncia/:id" element={<Ortodoncia />} />
          <Route path="control-financiero" element={<ControlFinanciero />} />
          <Route path="horarios" element={<HorariosAtencion />} />
          <Route path="perfil" element={<Perfil />} />
        </Route>
        <Route path="*" element={<Navigate to="/" replace />} />
      </Routes>
    </Router>
  );
}
  
export default App
