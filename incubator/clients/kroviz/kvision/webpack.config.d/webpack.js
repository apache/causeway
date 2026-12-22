// The code contains bare requires of web resources, e.g. require("css/kroviz.css")
// and io.kvision.require("img/incode_we_share.jpg").  Webpack treats those as
// module requests (not relative paths), so the directory that KGP copies the
// processed resources (css/, img/, fonts/, ...) into — the package's `kotlin`
// dir, which sits next to the generated entry script — must be added to
// resolve.modules.  __dirname is the per-project webpack package directory
// (build/js/packages/kroviz-kvision/), so the path works regardless of where
// the project sits inside the Gradle build.
const path = require("path");
config.resolve.modules.push(path.join(__dirname, "kotlin"));

if (config.devServer) {
    config.devServer.hot = true;
    config.devtool = 'eval-cheap-source-map';
} else {
    config.devtool = undefined;
}

// disable bundle size warning
config.performance = {
    assetFilter: function (assetFilename) {
        return !assetFilename.endsWith('.js');
    },
};
