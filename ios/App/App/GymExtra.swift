import AudioToolbox
import Capacitor
import UIKit

/// Vibration und „Bildschirm anlassen“: Beides kann die Webansicht auf dem iPhone nicht selbst.
@objc(GymExtra)
public class GymExtra: CAPPlugin, CAPBridgedPlugin {
    public let identifier = "GymExtra"
    public let jsName = "GymExtra"
    public let pluginMethods: [CAPPluginMethod] = [
        CAPPluginMethod(name: "buzz", returnType: CAPPluginReturnPromise),
        CAPPluginMethod(name: "wach", returnType: CAPPluginReturnPromise)
    ]

    /// Zweimal kurz vibrieren, wenn die Pause vorbei ist und die App offen ist
    @objc func buzz(_ call: CAPPluginCall) {
        AudioServicesPlaySystemSound(kSystemSoundID_Vibrate)
        DispatchQueue.main.asyncAfter(deadline: .now() + 0.6) {
            AudioServicesPlaySystemSound(kSystemSoundID_Vibrate)
        }
        call.resolve()
    }

    /// Solange die Stoppuhr läuft, sperrt sich das iPhone nicht von selbst
    @objc func wach(_ call: CAPPluginCall) {
        let an = call.getBool("an", false)
        DispatchQueue.main.async {
            UIApplication.shared.isIdleTimerDisabled = an
            call.resolve()
        }
    }
}

/// Fenster der App. Meldet die eigene Erweiterung an.
class GymViewController: CAPBridgeViewController {
    override func capacitorDidLoad() {
        bridge?.registerPluginInstance(GymExtra())
    }
}
