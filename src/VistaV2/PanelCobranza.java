package VistaV2;
/** Compatibilidad de llamadas antiguas. El centro unificado es la única interfaz operativa. */
@Deprecated
public class PanelCobranza extends PanelCobranzaRapidaV2 {
    public PanelCobranza(){super();}
    PanelCobranza(boolean consultarDatos){super(consultarDatos);}
}
