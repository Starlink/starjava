stilts plot2plane \
       xpix=1000 \
       in=Gaia_DR4_373069831518646528-continuous.vot \
       icmd='addcol empty slice(array(0),0,0)' \
       xs=XP_SAMPLED_WAVELENGTHS_DR4 \
       yerrhis='xpSampledErrorsDr4(bp_coefficient_errors,bp_coefficient_correlations,rp_coefficient_errors,rp_coefficient_correlations)' \
       color_brx=grey thick_brx=3 \
       layer_brx=lines \
          ys_brx='xpSampledFluxesDr4(bp_coefficients,rp_coefficients)' \
       layer_brxe=yerrors thick_brxe=0 errorbar_brxe=capped_lines \
       color_bx=blue \
       layer_bx=lines \
          ys_bx='xpSampledFluxesDr4(bp_coefficients,empty)' \
       layer_bxe=yerrors \
       color_rx=red \
       layer_rx=lines \
          ys_rx='xpSampledFluxesDr4(empty,rp_coefficients)' \
       layer_rxe=yerrors \
