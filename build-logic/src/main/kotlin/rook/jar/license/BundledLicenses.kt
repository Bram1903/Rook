package rook.jar.license

import org.gradle.api.provider.SetProperty

interface BundledLicenses {

    val code: SetProperty<BundledCode>
}
