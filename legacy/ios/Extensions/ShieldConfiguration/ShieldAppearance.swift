import ManagedSettings
import ManagedSettingsUI
import UIKit

final class ShieldAppearance: ShieldConfigurationDataSource {
    override func configuration(shielding application: Application) -> ShieldConfiguration {
        let buttonTitle: String
        let explanation: String
        let closeButton: ShieldConfiguration.Label?
        if #available(iOS 26.5, *) {
            buttonTitle = "Abrir Acclivitas"
            explanation = "Consulte seu saldo ou continue uma lição. Você também pode abrir o Acclivitas pela Tela de Início."
            closeButton = .init(text: "Fechar app", color: .systemBlue)
        } else {
            buttonTitle = "Fechar app"
            explanation = "Abra o Acclivitas pela Tela de Início para consultar o saldo ou estudar."
            closeButton = nil
        }
        return ShieldConfiguration(
            backgroundColor: .systemBackground,
            icon: UIImage(systemName: "hourglass")?.withTintColor(.systemBlue, renderingMode: .alwaysOriginal),
            title: .init(text: "Pausa do Acclivitas", color: .label),
            subtitle: .init(text: explanation, color: .secondaryLabel),
            primaryButtonLabel: .init(text: buttonTitle, color: .white),
            primaryButtonBackgroundColor: UIColor(red: 0.11, green: 0.35, blue: 0.68, alpha: 1),
            secondaryButtonLabel: closeButton
        )
    }
}
