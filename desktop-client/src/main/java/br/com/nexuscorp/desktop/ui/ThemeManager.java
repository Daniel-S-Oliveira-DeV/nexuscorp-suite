package br.com.nexuscorp.desktop.ui;

import atlantafx.base.theme.PrimerDark;
import atlantafx.base.theme.PrimerLight;
import br.com.nexuscorp.shared.enums.TemaUi;
import javafx.application.Application;

public class ThemeManager {

    private TemaUi temaAtual = TemaUi.PRIMER_DARK;

    public void aplicar(TemaUi tema) {
        TemaUi alvo = tema != null ? tema : TemaUi.PRIMER_DARK;
        this.temaAtual = alvo;
        if (alvo == TemaUi.PRIMER_LIGHT) {
            Application.setUserAgentStylesheet(new PrimerLight().getUserAgentStylesheet());
        } else {
            Application.setUserAgentStylesheet(new PrimerDark().getUserAgentStylesheet());
        }
    }

    public TemaUi alternar() {
        TemaUi proximo = (temaAtual == TemaUi.PRIMER_DARK) ? TemaUi.PRIMER_LIGHT : TemaUi.PRIMER_DARK;
        aplicar(proximo);
        return proximo;
    }

    public TemaUi getTemaAtual() {
        return temaAtual;
    }
}